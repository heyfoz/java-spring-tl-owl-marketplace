"""Manage OWL's local Google Maps key in the current user's system credential store."""

import argparse
import getpass
import os
from pathlib import Path
import shutil
import subprocess
import sys
import warnings


SERVICE = "OWL Marketplace"
ACCOUNT = "google-geocoding"
PROJECT = Path(__file__).resolve().parent.parent


def system_store():
    if sys.platform == "darwin":
        from keyring.backends.macOS import Keyring
    elif sys.platform == "win32":
        from keyring.backends.Windows import WinVaultKeyring as Keyring
    elif sys.platform.startswith("linux"):
        from keyring.backends.SecretService import Keyring
    else:
        raise SystemExit("Use a supported desktop or configure a server secret as described in the README.")
    return Keyring()


def run_local(key):
    jars = sorted(path for path in (PROJECT / "build" / "libs").glob("*.jar")
                  if not path.name.endswith("-plain.jar"))
    if len(jars) != 1:
        raise SystemExit("Build the application with the Gradle clean bootJar tasks first.")
    java = shutil.which("java")
    if os.environ.get("JAVA_HOME"):
        java = str(Path(os.environ["JAVA_HOME"]) / "bin" / ("java.exe" if os.name == "nt" else "java"))
    if not java:
        raise SystemExit("Install Java 17 and set JAVA_HOME or add java to PATH.")
    env = os.environ.copy()
    env["GOOGLE_MAPS_API_KEY"] = key
    command = [java, "-jar", str(jars[0]), "--server.address=127.0.0.1",
               "--spring.profiles.active=local"]
    return subprocess.run(command, env=env, cwd=PROJECT).returncode


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=["save", "run", "remove"])
    action = parser.parse_args().action
    try:
        from keyring.errors import KeyringError
        store = system_store()
    except (ImportError, RuntimeError):
        raise SystemExit("Install keyring in the project virtual environment and unlock your system credential store.")

    try:
        if action == "save":
            if not sys.stdin.isatty():
                raise SystemExit("Run save in an interactive terminal for a hidden prompt.")
            with warnings.catch_warnings():
                warnings.simplefilter("error", getpass.GetPassWarning)
                key = getpass.getpass("Google Maps API key (hidden): ").strip()
            if not key or any(char.isspace() for char in key):
                raise SystemExit("Enter a nonempty API key without spaces.")
            store.set_password(SERVICE, ACCOUNT, key)
            print("Saved in the system credential store.")
            return 0
        key = store.get_password(SERVICE, ACCOUNT)
        if action == "remove":
            if key is not None:
                store.delete_password(SERVICE, ACCOUNT)
            print("Local credential removed.")
            return 0
    except (KeyringError, RuntimeError, OSError, getpass.GetPassWarning):
        raise SystemExit("Could not use the system credential store or hidden prompt. Check your desktop session and vault.")

    if not key:
        raise SystemExit("No local Google Maps key found. Run save first, or use the key-free setup in the README.")
    return run_local(key)


if __name__ == "__main__":
    sys.exit(main())
