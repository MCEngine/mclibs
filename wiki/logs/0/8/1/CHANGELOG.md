# Changelog: 0.8.1

**Released:** 2026-12-25

A fix for plugins that store in PostgreSQL with `ssl: true`.

## Fixed

- `ssl: true` refused every PostgreSQL server, unless the machine had the file `~/.postgresql/root.crt`. The certificate is now checked with the authorities that Java knows, as for MySQL.

## Upgrading

Replace the jar and restart. The plugins need no update.
