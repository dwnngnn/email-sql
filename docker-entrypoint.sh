#!/bin/sh
set -e

PORT="${PORT:-8080}"
DB_URL="${DB_URL:-jdbc:postgresql://localhost:5433/murach}"
DB_USER="${DB_USER:-postgres}"
DB_PASSWORD="${DB_PASSWORD:-password}"

# Cap nhat cong HTTP cua Tomcat theo bien moi truong PORT cua Render
sed -i "s/port=\"8080\"/port=\"${PORT}\"/" /usr/local/tomcat/conf/server.xml

# Ghi de cau hinh Connection Pool (ROOT.xml) tu bien moi truong khi deploy Render
mkdir -p /usr/local/tomcat/conf/Catalina/localhost
cat <<EOF > /usr/local/tomcat/conf/Catalina/localhost/ROOT.xml
<?xml version="1.0" encoding="UTF-8"?>
<Context>
    <Resource name="jdbc/murach"
              auth="Container"
              type="javax.sql.DataSource"
              driverClassName="org.postgresql.Driver"
              url="${DB_URL}"
              username="${DB_USER}"
              password="${DB_PASSWORD}"
              maxTotal="100"
              maxIdle="30"
              maxWaitMillis="10000" />
</Context>
EOF

exec catalina.sh run
