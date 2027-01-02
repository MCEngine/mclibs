---
name: Add Account Pages
description: Release 0.17.1, the AI tool for pages can add pages and says how many there were before.
tags:
  - agents/history
date: 2027-01-02
---

# Add Account Pages

- `AccountTools` `_set_account_pages` takes `add_inventory_pages` and `add_ender_chest_pages`. Before, the AI had to work out the new number, and on a second try it added to the number it had just set.
- The answer names the pages before and after.
