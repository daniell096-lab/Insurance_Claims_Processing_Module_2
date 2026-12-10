# SecureLife Claim Processing and Monitoring

Requires JDK 25 and Maven 3.9+.

    mvn compile exec:java
    mvn compile exec:java -Dexec.args=70000    # custom amount threshold

`.mvn/jvm.config` enables native access for the foreign function demo.
In an IDE, add the VM option `--enable-native-access=ALL-UNNAMED`.
The `strlen` demo assumes a 64-bit platform.
