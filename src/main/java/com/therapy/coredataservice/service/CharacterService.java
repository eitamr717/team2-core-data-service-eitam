package com.therapy.coredataservice.service;

import com.therapy.coredataservice.dto.character.AnimationTriggerDto;
import com.therapy.coredataservice.dto.character.CharacterDto;
import com.therapy.coredataservice.entity.AnimationTrigger;
import com.therapy.coredataservice.entity.CharacterEntity;
import com.therapy.coredataservice.exception.ResourceNotFoundException;
import com.therapy.coredataservice.repository.CharacterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CharacterService {

    private final CharacterRepository characterRepository;

    public CharacterService(CharacterRepository characterRepository) {
        this.characterRepository = characterRepository;
    }

    @Transactional(readOnly = true)
    public List<CharacterDto> getAllCharacters() {
        return characterRepository.findAll()
                .stream()
                .map(this::toCharacterDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public CharacterDto getCharacterById(String characterId) {
        CharacterEntity character = characterRepository.findById(characterId)
                .orElseThrow(() -> new ResourceNotFoundException("Character not found with id: " + characterId));
        return toCharacterDto(character);
    }

    private CharacterDto toCharacterDto(CharacterEntity character) {
        List<AnimationTriggerDto> animations = character.getAvailableAnimations() == null
                ? List.of()
                : character.getAvailableAnimations()
                        .stream()
                        .map(this::toAnimationTriggerDto)
                        .toList();

        return new CharacterDto(
                character.getId(),
                character.getName(),
                character.getDescription(),
                character.getUnityModelAssetId(),
                character.getAvatarUrl(),
                character.getVoiceConfigId(),
                animations
        );
    }

    private AnimationTriggerDto toAnimationTriggerDto(AnimationTrigger trigger) {
        return new AnimationTriggerDto(
                trigger.getAnimationTriggerId(),
                trigger.getDisplayName(),
                trigger.getAiUsageDescription()
        );
    }
}
