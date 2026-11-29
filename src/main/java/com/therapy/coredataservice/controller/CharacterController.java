package com.therapy.coredataservice.controller;

import com.therapy.coredataservice.dto.character.CharacterDto;
import com.therapy.coredataservice.service.CharacterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/characters")
@Tag(name = "Contract 1: Character Catalog (Team 1)")
@SecurityRequirement(name = "bearerAuth")
public class CharacterController {

    private final CharacterService characterService;

    public CharacterController(CharacterService characterService) {
        this.characterService = characterService;
    }

    @GetMapping
    @Operation(summary = "List all 3D characters and their predefined animation triggers")
    public ResponseEntity<List<CharacterDto>> getAllCharacters() {
        return ResponseEntity.ok(characterService.getAllCharacters());
    }

    @GetMapping("/{characterId}")
    @Operation(summary = "Get a single 3D character and its predefined animation triggers by ID")
    public ResponseEntity<CharacterDto> getCharacterById(@PathVariable String characterId) {
        return ResponseEntity.ok(characterService.getCharacterById(characterId));
    }
}
