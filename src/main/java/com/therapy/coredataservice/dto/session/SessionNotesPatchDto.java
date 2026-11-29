package com.therapy.coredataservice.dto.session;

import jakarta.validation.constraints.NotNull;

/**
 * Contract 1.4 request DTO for PATCH /api/v1/sessions/{sessionId}/notes.
 */
public class SessionNotesPatchDto {

    @NotNull(message = "therapistSessionNotes is required")
    private String therapistSessionNotes;

    public SessionNotesPatchDto() {
    }

    public SessionNotesPatchDto(String therapistSessionNotes) {
        this.therapistSessionNotes = therapistSessionNotes;
    }

    public String getTherapistSessionNotes() {
        return therapistSessionNotes;
    }

    public void setTherapistSessionNotes(String therapistSessionNotes) {
        this.therapistSessionNotes = therapistSessionNotes;
    }
}
