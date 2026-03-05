package org.example.materialservice.service;

import org.example.materialservice.entity.Material;
import org.example.materialservice.entity.MaterialRecipient;

import java.util.List;

public interface MaterialParticipantOutboxPublisher {
    void participantAdded(Material material, List<MaterialRecipient> recipient);

    void participantRemoved(Material material, MaterialRecipient recipient);
}
