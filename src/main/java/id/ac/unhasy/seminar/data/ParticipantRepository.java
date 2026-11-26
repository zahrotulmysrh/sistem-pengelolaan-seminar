package id.ac.unhasy.seminar.data;

import id.ac.unhasy.seminar.model.Participant;
import id.ac.unhasy.seminar.model.ParticipantRegistration;

import java.time.LocalDateTime;
import java.util.List;

public interface ParticipantRepository {
    List<Participant> findAllParticipants();

    List<ParticipantRegistration> findAllRegistrations();

    void createParticipant(Participant participant);

    void deleteParticipant(String participantId);

    default void updateParticipant(Participant participant) {
        throw new UnsupportedOperationException("Pembaruan profil peserta belum didukung.");
    }

    ParticipantRegistration register(String seminarId, Participant participant, LocalDateTime registeredAt);

    default ParticipantRegistration registerForParticipant(
            String seminarId, String participantId, LocalDateTime registeredAt) {
        Participant participant = findAllParticipants().stream()
                .filter(item -> item.id().equals(participantId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Profil peserta tidak ditemukan."));
        return register(seminarId, participant, registeredAt);
    }

    void updateRegistration(ParticipantRegistration registration);

    void deleteRegistration(String registrationId);
}
