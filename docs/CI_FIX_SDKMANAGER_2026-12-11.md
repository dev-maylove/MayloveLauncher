# GitHub Actions Android SDK setup

## Action version
Uses `android-actions/setup-android@v4.0.4`, the latest release verified for this update.

This action installs/configures Android command-line tools, accepts SDK licenses by default, installs platform-tools, and adds `sdkmanager` to PATH. The workflow then installs `platforms;android-37` and `build-tools;36.0.0`.

## Why
The previous workflow called `sdkmanager` before installing Android SDK command-line tools, causing `sdkmanager: command not found` in both CI jobs.

## Verification
Workflow YAML parsed successfully and both jobs contain the setup action. A fresh GitHub Actions run is still required to validate package availability and compile the app.
