#!/bin/bash
# Installs Docker Engine and the Docker Compose plugin on Ubuntu 22.04 / Debian 12.
# Run once on the server before first deployment.

set -e

echo "=== Docker installieren ==="

sudo apt update
sudo apt install -y ca-certificates curl

sudo install -m 0755 -d /etc/apt/keyrings
sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
sudo chmod a+r /etc/apt/keyrings/docker.asc

echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] \
https://download.docker.com/linux/ubuntu \
$(. /etc/os-release && echo "$VERSION_CODENAME") stable" \
| sudo tee /etc/apt/sources.list.d/docker.list > /dev/null

sudo apt update
sudo apt install -y docker-ce docker-ce-cli containerd.io docker-compose-plugin

echo "=== Docker ohne sudo nutzbar machen ==="
sudo usermod -aG docker "$USER"

echo ""
echo "Installation abgeschlossen."
echo "Wichtig: Abmelden und neu anmelden (oder 'newgrp docker' ausführen), damit die Gruppenänderung wirksam wird."
