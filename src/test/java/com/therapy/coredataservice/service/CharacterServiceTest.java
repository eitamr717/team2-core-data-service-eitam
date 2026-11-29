package com.therapy.coredataservice.service;

import com.therapy.coredataservice.dto.character.AnimationTriggerDto;
import com.therapy.coredataservice.dto.character.CharacterDto;
import com.therapy.coredataservice.entity.AnimationTrigger;
import com.therapy.coredataservice.entity.CharacterEntity;
import com.therapy.coredataservice.exception.ResourceNotFoundException;
import com.therapy.coredataservice.repository.CharacterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CharacterServiceTest {

    @Mock
    private CharacterRepository characterRepository;

    @InjectMocks
    private CharacterService characterService;

    private CharacterEntity astro;
    private CharacterEntity rexWithNullAvatar;

    @BeforeEach
    void setUp() {
        AnimationTrigger wave = new AnimationTrigger(
                "WAVE_HELLO",
                "נפנוף לשלום",
                "השתמש בתחילת שיחה או בפרידה מהילד"
        );
        AnimationTrigger listen = new AnimationTrigger(
                "IDLE_LISTEN",
                "הקשבה",
                "השתמש כאשר הדמות מקשיבה או שואלת שאלה רגועה"
        );

        astro = new CharacterEntity(
                "char_astro",
                "אסטרו החוקר מהחלל",
                "דמות סקרנית, חמה ומעודדת המדברת בשפה מותאמת לילדים",
                "אתה אסטרו, חבר סקרן, חם ואמפתי.",
                "voice_astro_he_01",
                "Astro3DModel",
                List.of(wave, listen)
        );
        astro.setAvatarUrl("https://cdn.example.com/characters/char_astro.png");

        rexWithNullAvatar = new CharacterEntity(
                "char_rex",
                "רקס הדינוזאור הידידותי",
                "דינוזאור שובב, רגוע ואוהב משחקים",
                "אתה רקס, דינוזאור ידידותי.",
                "voice_rex_he_01",
                "Rex3DModel",
                null
        );
        rexWithNullAvatar.setAvatarUrl(null);
    }

    @Test
    void getAllCharactersMapsEntitiesIncludingNullableAvatarUrlAndAnimations() {
        when(characterRepository.findAll()).thenReturn(List.of(astro, rexWithNullAvatar));

        List<CharacterDto> result = characterService.getAllCharacters();

        assertThat(result).hasSize(2);

        CharacterDto astroDto = result.get(0);
        assertThat(astroDto.getId()).isEqualTo("char_astro");
        assertThat(astroDto.getName()).isEqualTo("אסטרו החוקר מהחלל");
        assertThat(astroDto.getDescription()).isEqualTo("דמות סקרנית, חמה ומעודדת המדברת בשפה מותאמת לילדים");
        assertThat(astroDto.getUnityModelAssetId()).isEqualTo("Astro3DModel");
        assertThat(astroDto.getAvatarUrl()).isEqualTo("https://cdn.example.com/characters/char_astro.png");
        assertThat(astroDto.getVoiceConfigId()).isEqualTo("voice_astro_he_01");
        assertThat(astroDto.getAvailableAnimations()).hasSize(2);

        AnimationTriggerDto firstTrigger = astroDto.getAvailableAnimations().get(0);
        assertThat(firstTrigger.getAnimationTriggerId()).isEqualTo("WAVE_HELLO");
        assertThat(firstTrigger.getDisplayName()).isEqualTo("נפנוף לשלום");
        assertThat(firstTrigger.getAiUsageDescription()).isEqualTo("השתמש בתחילת שיחה או בפרידה מהילד");

        CharacterDto rexDto = result.get(1);
        assertThat(rexDto.getId()).isEqualTo("char_rex");
        assertThat(rexDto.getAvatarUrl()).isNull();
        assertThat(rexDto.getAvailableAnimations()).isEmpty();
    }

    @Test
    void getCharacterByIdReturnsMappedDtoWhenFound() {
        when(characterRepository.findById("char_astro")).thenReturn(Optional.of(astro));

        CharacterDto dto = characterService.getCharacterById("char_astro");

        assertThat(dto.getId()).isEqualTo("char_astro");
        assertThat(dto.getName()).isEqualTo("אסטרו החוקר מהחלל");
        assertThat(dto.getAvatarUrl()).isEqualTo("https://cdn.example.com/characters/char_astro.png");
        assertThat(dto.getVoiceConfigId()).isEqualTo("voice_astro_he_01");
        assertThat(dto.getUnityModelAssetId()).isEqualTo("Astro3DModel");
        assertThat(dto.getAvailableAnimations()).hasSize(2);
    }

    @Test
    void getCharacterByIdThrowsResourceNotFoundExceptionWhenMissing() {
        when(characterRepository.findById("char_unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> characterService.getCharacterById("char_unknown"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("char_unknown");
    }
}
