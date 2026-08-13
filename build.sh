#!/bin/bash
cd webapp/src
javac -d ../out $(find . -name "*.java")
