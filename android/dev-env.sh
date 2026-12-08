#!/usr/bin/env bash
# Source this file from the repository root to use its project-local Android CLI tools.
_smriti_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
export JAVA_HOME="${_smriti_root}/.tools/jdk21/usr/lib/jvm/java-21-openjdk-amd64"
export ANDROID_HOME="${_smriti_root}/.tools/android-sdk"
export ANDROID_SDK_ROOT="${ANDROID_HOME}"
export GRADLE_USER_HOME="${_smriti_root}/.tools/gradle-home"
export ANDROID_CLI_BIN="${_smriti_root}/.tools/android-cli-bin/android"
export PATH="${_smriti_root}/.tools/android-cli-bin:${_smriti_root}/.tools/gradle-9.6.1/bin:${_smriti_root}/.tools/android-sdk/cmdline-tools/latest/bin:/home/monu/Downloads/platform-tools-latest-linux/platform-tools:${_smriti_root}/.tools/android-sdk/platform-tools:${_smriti_root}/.tools/android-sdk/build-tools/36.0.0:${JAVA_HOME}/bin:${PATH}"
unset _smriti_root
