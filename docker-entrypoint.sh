#!/bin/sh
set -eu

port="${PORT:-10000}"
case "$port" in
    ''|*[!0-9]*)
        echo "PORT must be a numeric port; received: $port" >&2
        exit 1
        ;;
esac

sed -i "s/port=\"8080\"/port=\"$port\"/" "$CATALINA_HOME/conf/server.xml"
exec catalina.sh run
