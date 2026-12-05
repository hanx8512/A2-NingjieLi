#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p out evidence
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d out src/*.java test/*.java
java -Dfile.encoding=UTF-8 -cp out AssignmentTwo
java -Dfile.encoding=UTF-8 -cp out ParkTests
