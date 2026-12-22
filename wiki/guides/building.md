# Build MCLibs

MCLibs builds with the Gradle wrapper. Gradle downloads Java 25 when the machine does not
have it.

```
./gradlew build
```

The server jar is `platforms/engine/build/libs/MCLibs-{version}.jar`.

To try a change in another plugin before it is released, publish the modules to the local
Maven repository and add `mavenLocal()` to that plugin's build while you test:

```
./gradlew publishToMavenLocal
```
