# Official Docker CLI. postgresql-client is added only so events can be inserted into tblSystemLog.
# https://hub.docker.com/_/docker
FROM docker:27-cli

RUN apk add --no-cache postgresql-client

COPY collect.sh /usr/local/bin/collect.sh
RUN sed -i 's/\r$//' /usr/local/bin/collect.sh && chmod +x /usr/local/bin/collect.sh

ENTRYPOINT ["/usr/local/bin/collect.sh"]
