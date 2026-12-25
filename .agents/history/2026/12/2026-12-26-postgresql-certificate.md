---
name: PostgreSQL Certificate
description: The certificate check of PostgreSQL uses the authorities of Java instead of a file few servers have.
tags:
  - agents/history
date: 2026-12-26
---

# PostgreSQL Certificate

`JdbcUrls.postgresql` with `verifyTls` refused every server, because the driver looks only in `~/.postgresql/root.crt` by default. The address now names `DefaultJavaSSLFactory`, which reads the trust store of Java as MySQL does.

Checked against a local PostgreSQL 16 with TLS: a certificate of an unknown authority and a wrong host name are refused, a trusted one connects with TLS 1.3.
