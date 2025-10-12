package com.example.converter.core;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Configuration describing how pdf2epubEX should be located and invoked.
 */
public final class Pdf2EpubExSettings {

    private final ExecutionMode executionMode;
    private final String dockerImage;
    private final List<String> dockerExtraArgs;
    private final Path localExecutable;
    private final boolean respondToReflowPrompt;

    private Pdf2EpubExSettings(Builder builder) {
        this.executionMode = builder.executionMode;
        this.dockerImage = builder.dockerImage;
        this.dockerExtraArgs = List.copyOf(builder.dockerExtraArgs);
    this.localExecutable = builder.localExecutable;
    this.respondToReflowPrompt = builder.respondToReflowPrompt;
    }

    public ExecutionMode getExecutionMode() {
        return executionMode;
    }

    public String getDockerImage() {
        return dockerImage;
    }

    public List<String> getDockerExtraArgs() {
        return dockerExtraArgs;
    }

    public Path getLocalExecutable() {
        return localExecutable;
    }

    public boolean isRespondToReflowPrompt() {
        return respondToReflowPrompt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private ExecutionMode executionMode = ExecutionMode.DOCKER;
    private String dockerImage = "pdf-epub-converter/pdf2epub:local";
        private final List<String> dockerExtraArgs = new ArrayList<>();
        private Path localExecutable;
    private boolean respondToReflowPrompt;

        public Builder executionMode(ExecutionMode executionMode) {
            this.executionMode = Objects.requireNonNull(executionMode, "executionMode");
            return this;
        }

        public Builder dockerImage(String dockerImage) {
            this.dockerImage = Objects.requireNonNull(dockerImage, "dockerImage");
            return this;
        }

        public Builder dockerExtraArgs(List<String> dockerExtraArgs) {
            this.dockerExtraArgs.clear();
            if (dockerExtraArgs != null) {
                this.dockerExtraArgs.addAll(dockerExtraArgs);
            }
            return this;
        }

        public Builder addDockerExtraArg(String arg) {
            this.dockerExtraArgs.add(Objects.requireNonNull(arg, "arg"));
            return this;
        }

        public Builder localExecutable(Path localExecutable) {
            this.localExecutable = localExecutable;
            return this;
        }

        public Builder respondToReflowPrompt(boolean respondToReflowPrompt) {
            this.respondToReflowPrompt = respondToReflowPrompt;
            return this;
        }

        public Pdf2EpubExSettings build() {
            if (executionMode == ExecutionMode.LOCAL && localExecutable == null) {
                throw new IllegalStateException("localExecutable must be provided for LOCAL mode");
            }
            return new Pdf2EpubExSettings(this);
        }
    }
}
