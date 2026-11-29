#!/bin/bash
(
    case "$MYSQL_DATABASE" in
        ''|*[!a-zA-Z0-9_]*) echo "Invalid MYSQL_DATABASE" >&2; exit 1 ;;
    esac
    case "$MYSQL_READER_PASSWORD" in
        ''|*[!0-9a-fA-F]*) echo "MYSQL_READER_PASSWORD must contain only hexadecimal characters" >&2; exit 1 ;;
    esac
    if [ "${#MYSQL_READER_PASSWORD}" -lt 32 ] || [ "${#MYSQL_READER_PASSWORD}" -gt 64 ]; then
        echo "MYSQL_READER_PASSWORD must contain 32 to 64 characters" >&2
        exit 1
    fi

    # 초기 운영 스키마의 읽기 전용 계정
    schema=${MYSQL_DATABASE//_/\\_}
    MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql --protocol=socket --socket=/var/run/mysqld/mysqld.sock -u root <<SQL
CREATE USER 'archive_reader'@'%' IDENTIFIED BY '${MYSQL_READER_PASSWORD}';
GRANT SELECT ON \`${schema}\`.* TO 'archive_reader'@'%';
SQL
)
