#!/usr/bin/env bash
# Build and pack DotKtX.MaterialKolor.Utilities into clr/artifacts/packages; extra arguments go to dotnet.
set -euo pipefail
CLR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)"
cd "$CLR"
rm -f artifacts/packages/DotKtX.MaterialKolor.*.nupkg
dotnet pack src/Utilities/Utilities.ktproj -c Release -m:1 -o artifacts/packages "$@"
ls artifacts/packages/*.nupkg
