"""Mesmo código em reexecuções. A faixa de releases começa após 0.1.0 (1)."""
import os
import re


def version(tag):
    match = re.fullmatch(r"v(0|[1-9][0-9]{0,3})\.(0|[1-9][0-9]{0,2})\.(0|[1-9][0-9]{0,2})", tag)
    if not match:
        raise ValueError("Use uma tag estável vMAJOR.MINOR.PATCH, por exemplo v0.1.1")
    major, minor, patch = map(int, match.groups())
    code = major * 1_000_000 + minor * 1_000 + patch - 999
    if not 2 <= code <= 2_100_000_000:
        raise ValueError("Versão fora da faixa após v0.1.0")
    return tag[1:], code


if __name__ == "__main__":
    name, code = version(os.environ["GITHUB_REF_NAME"])
    with open(os.environ["GITHUB_ENV"], "a", encoding="utf-8") as env:
        print(f"DSXTROSE_VERSION={name}", file=env)
        print(f"DSXTROSE_CODE={code}", file=env)
