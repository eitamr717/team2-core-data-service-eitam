package com.therapy.coredataservice.dto.character;

import java.util.ArrayList;
import java.util.List;

public class CharacterDto {

    private String id;
    private String name;
    private String description;
    private String unityModelAssetId;
    private String avatarUrl;
    private String voiceConfigId;
    private List<AnimationTriggerDto> availableAnimations = new ArrayList<>();

    public CharacterDto() {
    }

    public CharacterDto(
            String id,
            String name,
            String description,
            String unityModelAssetId,
            String avatarUrl,
            String voiceConfigId,
            List<AnimationTriggerDto> availableAnimations
    ) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.unityModelAssetId = unityModelAssetId;
        this.avatarUrl = avatarUrl;
        this.voiceConfigId = voiceConfigId;
        this.availableAnimations = availableAnimations == null
                ? new ArrayList<>()
                : new ArrayList<>(availableAnimations);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getUnityModelAssetId() {
        return unityModelAssetId;
    }

    public void setUnityModelAssetId(String unityModelAssetId) {
        this.unityModelAssetId = unityModelAssetId;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public String getVoiceConfigId() {
        return voiceConfigId;
    }

    public void setVoiceConfigId(String voiceConfigId) {
        this.voiceConfigId = voiceConfigId;
    }

    public List<AnimationTriggerDto> getAvailableAnimations() {
        return availableAnimations;
    }

    public void setAvailableAnimations(List<AnimationTriggerDto> availableAnimations) {
        this.availableAnimations = availableAnimations == null
                ? new ArrayList<>()
                : new ArrayList<>(availableAnimations);
    }
}
