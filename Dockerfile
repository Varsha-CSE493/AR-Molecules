# syntax=docker/dockerfile:1
FROM eclipse-temurin:21-jdk-jammy

ENV ANDROID_SDK_ROOT=/opt/android-sdk
ENV ANDROID_HOME=/opt/android-sdk
ENV GRADLE_VERSION=9.3.1
ENV PATH="${PATH}:/opt/gradle/gradle-${GRADLE_VERSION}/bin:${ANDROID_SDK_ROOT}/cmdline-tools/latest/bin:${ANDROID_SDK_ROOT}/platform-tools"

RUN apt-get update && apt-get install -y --no-install-recommends \
    curl \
    unzip \
    ca-certificates \
    && rm -rf /var/lib/apt/lists/*

# Install Gradle 9.3.1 (matches gradle/wrapper/gradle-wrapper.properties)
RUN curl -fsSL "https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip" -o /tmp/gradle.zip \
    && mkdir -p /opt/gradle \
    && unzip -q /tmp/gradle.zip -d /opt/gradle \
    && rm /tmp/gradle.zip

# Install Android Command-Line Tools and accept SDK licenses
RUN mkdir -p "${ANDROID_SDK_ROOT}/cmdline-tools" \
    && curl -fsSL "https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip" -o /tmp/cmdline-tools.zip \
    && unzip -q /tmp/cmdline-tools.zip -d "${ANDROID_SDK_ROOT}/cmdline-tools" \
    && mv "${ANDROID_SDK_ROOT}/cmdline-tools/cmdline-tools" "${ANDROID_SDK_ROOT}/cmdline-tools/latest" \
    && rm /tmp/cmdline-tools.zip \
    && yes | sdkmanager --licenses >/dev/null \
    && sdkmanager "platform-tools" "platforms;android-36" "build-tools;36.0.0"

WORKDIR /workspace
COPY . /workspace

# Ensure debug.keystore exists for debugConfig signing (decode base64 if present, else generate)
RUN if [ ! -f debug.keystore ]; then \
      if [ -f debug.keystore.base64 ]; then \
        base64 -d debug.keystore.base64 > debug.keystore; \
      else \
        keytool -genkeypair -v -keystore debug.keystore -storepass android \
          -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 \
          -validity 10000 -dname "CN=Android Debug,O=Android,C=US"; \
      fi; \
    fi

# Build the debug APK and run unit tests
RUN gradle --no-daemon :app:testDebugUnitTest :app:assembleDebug

# Export built APK stage (optional: docker build --output type=local,dest=./out .)
CMD ["sh", "-c", "ls -lh app/build/outputs/apk/debug/app-debug.apk"]
