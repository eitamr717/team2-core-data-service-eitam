package com.therapy.coredataservice.dto.session;

import com.therapy.coredataservice.entity.SpeakerType;
import com.therapy.coredataservice.entity.TranscriptEntry;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

/**
 * Contract 1.4 DTO representing a single word-for-word transcript entry in a therapy session.
 */
public class TranscriptEntryDto {

    @NotNull(message = "sequenceNumber is required")
    @Min(value = 1, message = "sequenceNumber must be at least 1")
    private Integer sequenceNumber;

    @NotNull(message = "timestamp is required")
    private Instant timestamp;

    @NotNull(message = "speaker is required")
    private SpeakerType speaker;

    @NotBlank(message = "content is required")
    private String content;

    private String ttsDirectives;

    private String animationTriggerId;

    public TranscriptEntryDto() {
    }

    public TranscriptEntryDto(
            Integer sequenceNumber,
            Instant timestamp,
            SpeakerType speaker,
            String content,
            String ttsDirectives,
            String animationTriggerId
    ) {
        this.sequenceNumber = sequenceNumber;
        this.timestamp = timestamp;
        this.speaker = speaker;
        this.content = content;
        this.ttsDirectives = ttsDirectives;
        this.animationTriggerId = animationTriggerId;
    }

    public static TranscriptEntryDto from(TranscriptEntry entry) {
        return new TranscriptEntryDto(
                entry.getSequenceNumber(),
                entry.getTimestamp(),
                entry.getSpeaker(),
                entry.getContent(),
                entry.getTtsDirectives(),
                entry.getAnimationTriggerId()
        );
    }

    public Integer getSequenceNumber() {
        return sequenceNumber;
    }

    public void setSequenceNumber(Integer sequenceNumber) {
        this.sequenceNumber = sequenceNumber;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public SpeakerType getSpeaker() {
        return speaker;
    }

    public void setSpeaker(SpeakerType speaker) {
        this.speaker = speaker;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getTtsDirectives() {
        return ttsDirectives;
    }

    public void setTtsDirectives(String ttsDirectives) {
        this.ttsDirectives = ttsDirectives;
    }

    public String getAnimationTriggerId() {
        return animationTriggerId;
    }

    public void setAnimationTriggerId(String animationTriggerId) {
        this.animationTriggerId = animationTriggerId;
    }
}
