package com.offertrust.repository;

import com.offertrust.domain.OfficialOffer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OfficialOfferRepository extends JpaRepository<OfficialOffer, UUID> {
    Optional<OfficialOffer> findByReferenceCode(String referenceCode);
    List<OfficialOffer> findByOrganizationId(UUID organizationId);
    List<OfficialOffer> findByCandidateEmailIgnoreCase(String candidateEmail);
}
