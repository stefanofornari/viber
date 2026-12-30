# GraalVM native image spike

Can Viber's use of WebView work in a native image? This standalone app uses
[StaticFX](https://github.com/HebiRobotics/staticfx) and tries rendering a page,
measuring it from Java and calling Java from JavaScript.

```bash
mvn package          # needs GraalVM 25
target/spike
```

It is not Viber: none of Viber's libraries are included, and it uses
Java 25 and JavaFX 27, while Viber uses Java 26 and JavaFX 26.
