package com.therapy.coredataservice.dto.character;

public class AnimationTriggerDto {

    private String animationTriggerId;
    private String displayName;
    private String aiUsageDescription;

    public AnimationTriggerDto() {
    }

    public AnimationTriggerDto(String animationTriggerId, String displayName, String aiUsageDescription) {
        this.animationTriggerId = animationTriggerId;
        this.displayName = displayName;
        this.aiUsageDescription = aiUsageDescription;
    }

    public String getAnimationTriggerId() {
        return animationTriggerId;
    }

    public void setAnimationTriggerId(String animationTriggerId) {
        this.animationTriggerId = animationTriggerId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getAiUsageDescription() {
        return aiUsageDescription;
    }

    public void setAiUsageDescription(String aiUsageDescription) {
        this.aiUsageDescription = aiUsageDescription;
    }
}
