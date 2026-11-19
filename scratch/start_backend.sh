#!/data/data/com.termux/files/usr/bin/bash
export PATH=/data/data/com.termux/files/usr/bin:$PATH
cd /data/data/com.termux/files/home/entitykart

JDBC_URL="jdbc:mysql://127.0.0.1:3306/entitykart?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"

nohup java -Xmx512m -XX:+UseG1GC \
  -Dspring.datasource.url="${JDBC_URL}" \
  -Dspring.datasource.username=root \
  -Dspring.datasource.password="" \
  -Dspring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver \
  -Dspring.jpa.database-platform=org.hibernate.dialect.MySQLDialect \
  -Dspring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect \
  -jar /data/data/com.termux/files/home/entitykart/entitykart-monolith.jar \
  > /data/data/com.termux/files/home/entitykart/logs/backend.log 2>&1 &

echo "BACKEND_PID=$!"
