package com.offertrust.offer.service;

import com.offertrust.offer.dto.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface OfferService {
    OfferResponse issueOfficialOffer(Long hrUserId, IssueOfferRequest request, MultipartFile document);
    OfferResponse uploadCandidateOffer(Long candidateId, UploadOfferRequest request, MultipartFile document);
    OfferResponse verifyOffer(Long offerId, Long verifierUserId, VerifyOfferRequest request);
    OfferResponse updateOfferStatus(Long offerId, Long actorUserId, UpdateOfferStatusRequest request);
    List<OfferResponse> getCandidateOffers(Long candidateId);
    List<OfferResponse> getOrganizationOffers(Long hrUserId);
    OfferResponse verifyByOfferCode(String offerCode);
    List<OfferAuditLogResponse> getOfferAuditTrail(Long offerId, Long actorUserId);
    CandidateOfferCheckResponse checkCandidateOffersForHr(Long hrUserId, String candidateEmail);
}
