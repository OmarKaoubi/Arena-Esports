package com.esport.recruitment_service.service;

import com.esport.recruitment_service.dto.OpeningRequest;
import com.esport.recruitment_service.dto.OpeningResponse;
import com.esport.recruitment_service.entity.Opening;
import com.esport.recruitment_service.enums.OpeningStatus;
import com.esport.recruitment_service.exception.ResourceNotFoundException;
import com.esport.recruitment_service.repository.ApplicationRepository;
import com.esport.recruitment_service.repository.OpeningRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OpeningService {

    private final OpeningRepository openingRepository;
    private final ApplicationRepository applicationRepository;

    @Transactional
    public OpeningResponse create(OpeningRequest request) {
        Opening opening = Opening.builder()
                .organizationId(request.organizationId())
                .gameId(request.gameId())
                .title(request.title())
                .description(request.description())
                .requiredRole(request.requiredRole())
                .minElo(request.minElo())
                .region(request.region())
                .deadline(request.deadline())
                .build();
        return OpeningResponse.from(openingRepository.save(opening));
    }

    @Transactional(readOnly = true)
    public List<OpeningResponse> findAll(Long gameId, OpeningStatus status, Long organizationId) {
        List<Opening> openings;
        if (organizationId != null) {
            openings = openingRepository.findByOrganizationId(organizationId);
        } else if (gameId != null && status != null) {
            openings = openingRepository.findByGameIdAndStatus(gameId, status);
        } else if (gameId != null) {
            openings = openingRepository.findByGameId(gameId);
        } else if (status != null) {
            openings = openingRepository.findByStatus(status);
        } else {
            openings = openingRepository.findAll();
        }
        return openings.stream().map(OpeningResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public OpeningResponse findById(Long id) {
        return OpeningResponse.from(getOpening(id));
    }

    @Transactional
    public OpeningResponse update(Long id, OpeningRequest request) {
        Opening opening = getOpening(id);
        if (opening.getStatus() != OpeningStatus.OPEN) {
            throw new IllegalStateException("Only an OPEN opening can be modified");
        }
        opening.setOrganizationId(request.organizationId());
        opening.setGameId(request.gameId());
        opening.setTitle(request.title());
        opening.setDescription(request.description());
        opening.setRequiredRole(request.requiredRole());
        opening.setMinElo(request.minElo());
        opening.setRegion(request.region());
        opening.setDeadline(request.deadline());
        return OpeningResponse.from(openingRepository.save(opening));
    }

    @Transactional
    public OpeningResponse close(Long id) {
        Opening opening = getOpening(id);
        if (opening.getStatus() == OpeningStatus.CLOSED) {
            throw new IllegalStateException("Opening is already CLOSED");
        }
        opening.setStatus(OpeningStatus.CLOSED);
        return OpeningResponse.from(openingRepository.save(opening));
    }

    @Transactional
    public void delete(Long id) {
        Opening opening = getOpening(id);
        applicationRepository.deleteByOpeningId(id);
        openingRepository.delete(opening);
    }

    private Opening getOpening(Long id) {
        return openingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Opening " + id + " not found"));
    }
}
