"""Backup e restauracao dos percursos do Control Hub Marechal.

Uso:
    python marechal_saves.py backup
    python marechal_saves.py verify backups/percursos_YYYYMMDD_HHMMSS
    python marechal_saves.py restore backups/percursos_YYYYMMDD_HHMMSS --slot 3

Restaurar exige que o OpMode esteja parado e cria outro backup antes da escrita.
"""

import argparse
from datetime import datetime
import hashlib
import json
from pathlib import Path
import re
import shutil
import struct
import subprocess
import sys
import zipfile


SERIAL = "192.168.43.1:5555"
APP_FILES = "/data/data/com.qualcomm.ftcrobotcontroller/files"
BACKUPS = Path(__file__).resolve().parent / "backups"
ARQUIVO_SLOT_1 = "marechal_trajeto_gravado_v2.bin"
PADRAO_PERCURSO = re.compile(
    r"marechal_trajeto_gravado_(?:v1\.bin|v2(?:_slot_(?:[1-9]|10))?\.bin)(?:\.bak)?$"
)
CALIBRACAO = "marechal_calibracao_tracao_v1.properties"


def adb_exe():
    encontrado = shutil.which("adb")
    if encontrado:
        return encontrado
    padrao = Path.home() / "AppData/Local/Android/Sdk/platform-tools/adb.exe"
    if padrao.is_file():
        return str(padrao)
    raise RuntimeError("adb nao encontrado no PATH nem no Android SDK do usuario")


def adb(*args):
    resultado = subprocess.run(
        [adb_exe(), "-s", SERIAL, *args], capture_output=True, check=False
    )
    if resultado.returncode:
        erro = resultado.stderr.decode("utf-8", "replace").strip()
        raise RuntimeError(f"adb falhou: {erro or resultado.stdout!r}")
    return resultado.stdout


def arquivos_remotos():
    nomes = adb("shell", "su", "0", "ls", "-1", APP_FILES).decode(
        "utf-8", "replace"
    ).splitlines()
    return sorted(
        nome.strip() for nome in nomes
        if PADRAO_PERCURSO.fullmatch(nome.strip()) or nome.strip() == CALIBRACAO
    )


def descricao(nome, dados):
    if nome == CALIBRACAO:
        return {"tipo": "calibracao"}
    if nome.startswith("marechal_trajeto_gravado_v1"):
        slot = "legado"
    else:
        encontrado = re.search(r"_slot_(\d+)\.bin", nome)
        slot = int(encontrado.group(1)) if encontrado else 1
    info = {"slot": slot}
    if len(dados) >= 16:
        assinatura, duracao, amostras = struct.unpack(">IdI", dados[:16])
        tamanho_amostra = {0x4D475232: 53, 0x4D475233: 61}.get(assinatura)
        if tamanho_amostra is not None:
            info.update(
                formato="v2" if tamanho_amostra == 53 else "v3",
                duracao_s=round(duracao, 3),
                amostras=amostras,
                estrutura_integra=len(dados) == 16 + amostras * tamanho_amostra,
            )
        else:
            info["formato"] = "legado/desconhecido"
    return info


def copia(nome):
    remoto = f"{APP_FILES}/{nome}"
    for _ in range(2):
        dados = adb("exec-out", "su", "0", "cat", remoto)
        saida = adb("shell", "su", "0", "md5sum", remoto).decode(
            "utf-8", "replace"
        )
        md5_remoto = saida.split()[0].lower()
        if hashlib.md5(dados).hexdigest() == md5_remoto:
            return dados, md5_remoto
    raise RuntimeError(f"Hash diferente apos duas leituras: {nome}")


def criar_backup():
    nomes = arquivos_remotos()
    if not nomes:
        raise RuntimeError("Nenhum percurso encontrado no Control Hub")
    BACKUPS.mkdir(exist_ok=True)
    carimbo = datetime.now().strftime("%Y%m%d_%H%M%S")
    pasta = BACKUPS / f"percursos_{carimbo}"
    sufixo = 2
    while pasta.exists():
        pasta = BACKUPS / f"percursos_{carimbo}_{sufixo}"
        sufixo += 1
    pasta.mkdir()
    entradas = []
    for nome in nomes:
        dados, md5_remoto = copia(nome)
        (pasta / nome).write_bytes(dados)
        entrada = {
            "arquivo": nome,
            "bytes": len(dados),
            "sha256": hashlib.sha256(dados).hexdigest(),
            "md5_control_hub": md5_remoto,
            **descricao(nome, dados),
        }
        entradas.append(entrada)
        rotulo = f"slot {entrada['slot']}" if "slot" in entrada else "calibracao"
        print(f"Copiado: {nome} ({rotulo}, {len(dados)} bytes)")
    manifesto = {
        "criado_em": datetime.now().astimezone().isoformat(),
        "dispositivo": SERIAL,
        "origem": APP_FILES,
        "arquivos": entradas,
    }
    (pasta / "manifesto.json").write_text(
        json.dumps(manifesto, indent=2, ensure_ascii=False) + "\n", encoding="utf-8"
    )
    (pasta / "LEIA-ME.txt").write_text(
        "Copia dos percursos e da calibracao do Control Hub Marechal.\n"
        "Nao edite os arquivos .bin. Para conferir: python marechal_saves.py verify <pasta>\n"
        "Para restaurar um slot: pare o OpMode e execute\n"
        "python marechal_saves.py restore <pasta> --slot NUMERO\n"
        "O programa faz outro backup antes de restaurar e pede confirmacao.\n",
        encoding="utf-8",
    )
    arquivo_zip = pasta.with_suffix(".zip")
    with zipfile.ZipFile(arquivo_zip, "w", zipfile.ZIP_DEFLATED) as zip_saida:
        for item in pasta.iterdir():
            zip_saida.write(item, item.name)
    verificar(pasta)
    print(f"\nBackup verificado: {pasta}")
    print(f"Arquivo ZIP: {arquivo_zip}")
    return pasta


def verificar(pasta):
    manifesto = json.loads((pasta / "manifesto.json").read_text(encoding="utf-8"))
    for entrada in manifesto["arquivos"]:
        caminho = pasta / entrada["arquivo"]
        dados = caminho.read_bytes()
        if len(dados) != entrada["bytes"] or hashlib.sha256(dados).hexdigest() != entrada["sha256"]:
            raise RuntimeError(f"Backup danificado: {caminho}")
    return manifesto


def restaurar(pasta, nome):
    manifesto = verificar(pasta)
    entrada = next((e for e in manifesto["arquivos"] if e["arquivo"] == nome), None)
    if entrada is None:
        raise RuntimeError(f"{nome} nao existe nesse backup")
    print(f"Restaurar {nome} ({entrada['bytes']} bytes) em {SERIAL}.")
    print("Pare o OpMode no Driver Station antes de continuar.")
    if input("Digite RESTAURAR para confirmar: ").strip() != "RESTAURAR":
        print("Cancelado; nenhum arquivo no Hub foi alterado.")
        return
    print("Criando copia dos saves atuais antes da restauracao...")
    criar_backup()
    uid_gid = adb("shell", "su", "0", "stat", "-c", "%u:%g", APP_FILES).decode().strip()
    contexto = adb("shell", "su", "0", "ls", "-Zd", APP_FILES).decode().split()[0]
    remoto = f"{APP_FILES}/{nome}"
    temporario_app = f"{remoto}.restaurando"
    temporario_sd = f"/sdcard/Download/marechal_restaurar_{nome}"
    adb("push", str(pasta / nome), temporario_sd)
    try:
        adb("shell", "su", "0", "cp", temporario_sd, temporario_app)
        adb("shell", "su", "0", "chown", uid_gid, temporario_app)
        adb("shell", "su", "0", "chmod", "600", temporario_app)
        adb("shell", "su", "0", "chcon", contexto, temporario_app)
        adb("shell", "su", "0", "mv", "-f", temporario_app, remoto)
        restaurado = adb("exec-out", "su", "0", "cat", remoto)
        if hashlib.sha256(restaurado).hexdigest() != entrada["sha256"]:
            raise RuntimeError("Restauracao concluida, mas o hash remoto nao confere")
        print(f"Restaurado e verificado: {nome}")
    finally:
        adb("shell", "su", "0", "rm", "-f", temporario_app)
        adb("shell", "su", "0", "rm", "-f", temporario_sd)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="comando", required=True)
    sub.add_parser("backup")
    conferir = sub.add_parser("verify")
    conferir.add_argument("pasta", type=Path)
    restauracao = sub.add_parser("restore")
    restauracao.add_argument("pasta", type=Path)
    escolha = restauracao.add_mutually_exclusive_group(required=True)
    escolha.add_argument("--slot", type=int, choices=range(1, 11))
    escolha.add_argument("--file", dest="arquivo")
    args = parser.parse_args()
    if args.comando == "backup":
        criar_backup()
    elif args.comando == "verify":
        manifesto = verificar(args.pasta)
        print(f"Backup integro: {len(manifesto['arquivos'])} arquivos")
    else:
        nome = args.arquivo or (ARQUIVO_SLOT_1 if args.slot == 1 else
                                f"marechal_trajeto_gravado_v2_slot_{args.slot}.bin")
        if not (PADRAO_PERCURSO.fullmatch(nome) or nome == CALIBRACAO):
            raise RuntimeError("Nome de arquivo nao permitido")
        restaurar(args.pasta, nome)


if __name__ == "__main__":
    try:
        main()
    except (OSError, RuntimeError, ValueError, KeyError) as erro:
        print(f"ERRO: {erro}", file=sys.stderr)
        sys.exit(1)
