---
name: add-provider-function
description: Adds one function to MCLibsProvider, the API file of MCLibs. Use when plugins need a service of common that the provider does not offer yet.
metadata:
  tags: agents/skill
  updated: "2026-12-24"
---

# Add a Provider Function

`common/src/main/java/io/github/mcengine/mclibs/common/MCLibsProvider.java` is the API of `common`. Functions for GitHub, GitLab and versions go in `MCLibsGitProvider.java` beside it, under the same rules. MCLibs is stateless: the class is final, has a private constructor and only static functions.

1. Put the work in a class of its own under `common/src/main/java/io/github/mcengine/mclibs/common/{package}/`, one responsibility per class, with a test in `common/src/test/java/` at the same path. Only `common` and `api` types may appear: no server type. A service that needs a server type belongs in `bukkit` and is not wrapped.
2. Add the function to the provider: at most one guard, then one delegating call. No loop, stream, lock, thread, logging or instance field. `MCLibsProviderTest` fails on most of these.
3. Write its Javadoc. It is the only description of the API: what it does, parameters, what a future holds, when it fails, whether it may run on a game thread.
4. Keep it additive. Never remove or change an existing public type or method: released plugins run against the one installed jar. While the major version is `0`, only a minor version may break, with the owner's approval.

Example:

```java
/**
 * Tells whether a version is newer than the installed one.
 * Returns at once; may be called on a game thread.
 *
 * @param candidate the version offered
 * @param installed the version installed
 * @return true when the candidate is newer
 */
public static boolean isNewerVersion(String candidate, String installed) {
    return VersionComparator.isNewer(candidate, installed);
}
```

5. In the same commit, show the function in the `skills/mclibs-*/SKILL.md` that covers its job, or add `skills/mclibs-{verb}-{noun}/SKILL.md`. That folder is published: public contract only, readable without this repository, Java examples that compile.
6. Add a new type to the table in `wiki/information/modules.md`.
7. Run `./gradlew build`. No credential is needed.
