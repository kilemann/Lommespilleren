#!/usr/bin/env bash
# Versjonen står i package.json. Sjekker at README, nettsida og versjonslista i appen er oppdatert.
set -e
v=$(sed -n 's/.*"version": *"\([0-9.]*\)".*/\1/p' package.json)
fail=0
grep -q "\*\*Versjon:\*\* $v" README.md || { echo "README: **Versjon:** $v mangler"; fail=1; }
grep -q "^- \*\*$v\*\* –" README.md || { echo "README: linje for $v i «Versjoner» mangler"; fail=1; }
grep -q "Lommespilleren v$v" index.html || { echo "index.html: Lommespilleren v$v mangler"; fail=1; }
grep -q "v$v –" app/src/main/res/values/strings.xml || { echo "strings.xml: v$v mangler i versjonslista i info-vinduet"; fail=1; }
[ $fail = 0 ] && echo "Versjon $v er lik overalt"
exit $fail
