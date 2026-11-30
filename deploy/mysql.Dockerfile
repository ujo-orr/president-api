FROM mysql:8.4.13.1@sha256:8c233bad33d520a7aae1c1e619c3a9775f4a1ba2d463d692fada04ec7f40be00

RUN rpm -e mysql-shell

COPY --chmod=0444 deploy/mysql-reader.sh /docker-entrypoint-initdb.d/10-reader.sh
