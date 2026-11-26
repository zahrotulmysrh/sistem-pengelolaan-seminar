package id.ac.unhasy.seminar.data;

import id.ac.unhasy.seminar.model.CertificateRecord;
import id.ac.unhasy.seminar.model.CertificateTemplate;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public interface CertificateRepository {
    List<CertificateRecord> findAll();

    Optional<CertificateRecord> findByRegistrationId(String registrationId);

    String nextCertificateNumber(int year);

    void save(CertificateRecord certificate);

    CertificateTemplate findTemplate(String seminarId);

    CertificateTemplate saveTemplate(
            String seminarId, boolean useSystemTemplate, Path imageSource,
            int textXPercent, int textYPercent, int fontSize);

    Path getCertificatesDirectory();
}
