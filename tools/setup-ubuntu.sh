#!/bin/bash
# Installs what is needed to build and test on Ubuntu 24.04 without a screen. Run as root.
set -e
export DEBIAN_FRONTEND=noninteractive
apt-get update
apt-get install -y openjdk-25-jdk xvfb mesa-vulkan-drivers libgl1-mesa-dri
