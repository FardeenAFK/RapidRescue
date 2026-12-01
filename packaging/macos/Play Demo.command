#!/bin/zsh
# Opens RapidRescue and starts the guided demo.
cd "$(dirname "$0")"
open -a "$PWD/RapidRescue.app" --args --demo
