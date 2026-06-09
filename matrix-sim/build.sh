#!/bin/bash
set -e

JAVA_HOME=${JAVA_HOME:-$(dirname $(dirname $(readlink -f $(which java))))}
JAVAC="$JAVA_HOME/bin/javac"

if [ ! -f "$JAVAC" ]; then
    # Try common JDK locations
    for dir in /usr/lib/jvm/java-21* /usr/lib/jvm/default-java /usr/local/lib/jvm/java-21; do
        if [ -f "$dir/bin/javac" ]; then
            JAVAC="$dir/bin/javac"
            break
        fi
    done
fi

if [ ! -f "$JAVAC" ]; then
    echo "javac not found. Install JDK 21: sudo apt install openjdk-21-jdk"
    exit 1
fi

echo "Using javac: $JAVAC"
mkdir -p target/classes

find src/main/java -name "*.java" > /tmp/matrix_sources.txt
$JAVAC --release 21 -d target/classes @/tmp/matrix_sources.txt

# Package into JAR
cd target/classes
jar cfm ../matrix-sim.jar ../../MANIFEST.MF $(find . -name "*.class" | sed 's|^\./||')
cd ../..

echo ""
echo "Build successful! Run with: java -jar target/matrix-sim.jar"
