#!/bin/bash
# to be able to use https, we do need this and the storepass variable in .env

keystore_file="abach42.superhero.p12"
path="src/main/resources/.certs"

# Check if the keystore file exists then stop
if [ -f "$path/$keystore_file" ]; then
    echo " 🟢 keystore file already exists."
    exit 1
fi


# Locate keytool: prefer $JAVA_HOME, fall back to PATH (works on Linux, macOS, MinGW/MSYS, Cygwin)
keytool_path=""
for candidate in "$JAVA_HOME/bin/keytool" "$JAVA_HOME/bin/keytool.exe"; do
    if [ -n "$JAVA_HOME" ] && [ -x "$candidate" ]; then
        keytool_path="$candidate"
        break
    fi
done
if [ -z "$keytool_path" ]; then
    keytool_path=$(command -v keytool || command -v keytool.exe)
fi

if [ -z "$keytool_path" ]; then
    echo " ⛔ Error: keytool not found. Set JAVA_HOME or put keytool on the PATH."
    exit 1
fi

echo " 🔧 keytool: $keytool_path"

echo "The keystore file '$keystore_file' does not exist. Creating a new one..."

# Generate a new keystore using keytool command
"$keytool_path" -genkeypair \
        -alias abach42 \
        -keyalg RSA \
        -keysize 2048 \
        -storetype PKCS12 \
        -keystore $path/$keystore_file \
        -validity 365 \
        -dname "CN=localhost" \
        -ext "SAN=dns:localhost,ip:127.0.0.1" \
        -storepass onlyForLocalhost123

# Check if the keystore file exists 
if [ -f "$path/$keystore_file" ]; then
    echo " ✅ New keystore '$path/$keystore_file' created."
else
    echo " ⛔ Error: '$path/$keystore_file' not created."
    exit 1
fi