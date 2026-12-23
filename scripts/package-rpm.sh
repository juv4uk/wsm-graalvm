#!/usr/bin/env bash
set -euo pipefail

VERSION=$1
PAYLOAD=$2
OUT=$3
[ "$#" -eq 3 ] || { echo "usage: package-rpm.sh VERSION PAYLOAD_DIR OUTPUT_DIR" >&2; exit 2; }
PKG_VERSION=$(printf '%s' "$VERSION" | sed 's/^v//')
case "$PKG_VERSION" in [0-9]*.[0-9]*.[0-9]*) ;; *) echo "invalid version" >&2; exit 1 ;; esac
command -v rpmbuild >/dev/null || { echo "rpmbuild is required" >&2; exit 1; }

ROOT=$(mktemp -d)
trap 'rm -rf "$ROOT"' EXIT
mkdir -p "$ROOT"/{BUILD,RPMS,SOURCES,SPECS,SRPMS}
mkdir -p "$ROOT/SOURCES/wsm-graalvm-$PKG_VERSION"
cp -R "$PAYLOAD/." "$ROOT/SOURCES/wsm-graalvm-$PKG_VERSION/"

cat > "$ROOT/SPECS/wsm-graalvm.spec" <<EOF
Name:           wsm-graalvm
Version:        $PKG_VERSION
Release:        1
Summary:        WSM Lisp runtime on GraalVM
License:        LicenseRef-VOLNOSTI
BuildArch:      x86_64
Requires:       bash, coreutils, glibc, zlib

%description
Native WSM runtime executing the pinned my-lisp semantic authority.

%prep
mkdir -p %{_builddir}/wsm-graalvm-$PKG_VERSION
cp -a %{_sourcedir}/wsm-graalvm-$PKG_VERSION/. %{_builddir}/wsm-graalvm-$PKG_VERSION/

%build

%install
rm -rf %{buildroot}
mkdir -p %{buildroot}/usr
cp -a %{_builddir}/wsm-graalvm-$PKG_VERSION/. %{buildroot}/usr/

%files
/usr/bin/wsm
/usr/lib/wsm-graalvm
/usr/share/doc/wsm-graalvm
EOF

rpmbuild --define "_topdir $ROOT" -bb "$ROOT/SPECS/wsm-graalvm.spec"
cp "$ROOT/RPMS/x86_64/"*.rpm "$OUT/wsm-graalvm-$PKG_VERSION-linux-x86_64.rpm"
echo "RPM-OK $OUT/wsm-graalvm-$PKG_VERSION-linux-x86_64.rpm"
