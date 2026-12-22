#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p .models
base=https://huggingface.co/Xenova/all-MiniLM-L6-v2/resolve/main
fetch() {
    curl -fLsS --retry 2 "$base/$1" -o ".models/$2.part"
    echo "$3  .models/$2.part" | shasum -a 256 -c -
    mv ".models/$2.part" ".models/$2"
}
fetch onnx/model_quantized.onnx model.onnx afdb6f1a0e45b715d0bb9b11772f032c399babd23bfc31fed1c170afc848bdb1
fetch vocab.txt vocab.txt 07eced375cec144d27c900241f3e339478dec958f92fddbc551f295c992038a3
