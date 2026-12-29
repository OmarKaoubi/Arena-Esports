package com.esport.coaching.client;

/**
 * Contrat avec profile-service :
 * GET /api/profiles/coaches/{coachId}/validation  →  { "coachId": "...", "validated": true }
 */
public record CoachValidationResponse(String coachId, boolean validated) {}