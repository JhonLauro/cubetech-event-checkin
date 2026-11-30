#!/bin/sh
set -e
if [ -z "$DB_URL" ] && [ -n "$DATABASE_URL" ]; then
  proto_stripped="${DATABASE_URL#*://}"
  creds="${proto_stripped%%@*}"
  host_db="${proto_stripped#*@}"
  export DB_USERNAME="${creds%%:*}"
  export DB_PASSWORD="${creds#*:}"
  export DB_URL="jdbc:postgresql://${host_db}"
fi
exec java -Djava.security.egd=file:/dev/urandom -jar /app/app.jar
