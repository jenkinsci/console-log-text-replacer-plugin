package com.tzach.plugin.consolelogtextreplacer;

import hudson.Extension;
import hudson.util.Secret;
import jenkins.model.GlobalConfiguration;
import jenkins.model.GlobalConfigurationCategory;

import java.util.Comparator;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Extension
public class PipelineMaskingConfiguration extends GlobalConfiguration {
    private volatile Secret maskedText = Secret.fromString("");

    public PipelineMaskingConfiguration() {
        load();
    }

    @Override
    public GlobalConfigurationCategory getCategory() {
        return GlobalConfigurationCategory.get(GlobalConfigurationCategory.Security.class);
    }

    public String getMaskedText() {
        return Secret.toString(maskedText);
    }

    public void setMaskedText(String maskedText) {
        this.maskedText = Secret.fromString(maskedText);
        save();
    }

    Pattern maskingPattern() {
        String alternatives = getMaskedText().lines()
                .filter(value -> !value.isBlank())
                .distinct()
                .sorted(Comparator.comparingInt(String::length).reversed())
                .map(Pattern::quote)
                .collect(Collectors.joining("|"));
        return alternatives.isEmpty() ? null : Pattern.compile(alternatives);
    }
}
