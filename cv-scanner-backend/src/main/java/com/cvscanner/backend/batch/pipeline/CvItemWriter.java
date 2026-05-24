package com.cvscanner.backend.batch.pipeline;

import com.cvscanner.backend.model.Candidate;
import com.cvscanner.backend.repository.CandidateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CvItemWriter implements ItemWriter<Candidate> {

    private final CandidateRepository candidateRepository;

    @Override
    public void write(Chunk<? extends Candidate> chunk) throws Exception {
        System.out.println(">> [Spring Batch Writer] " + chunk.size() + " ədəd CV məlumatı toplu şəkildə bazaya yazılır...");
        candidateRepository.saveAll(chunk.getItems());
    }
}