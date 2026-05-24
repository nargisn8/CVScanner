package com.cvscanner.backend.repository;

import com.cvscanner.backend.model.Candidate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CandidateRepository extends JpaRepository<Candidate, Long> {


    List<Candidate> findBySkillsContainingIgnoreCase(String skill);


    List<Candidate> findByLocationIgnoreCase(String location);

    List<Candidate> findByJobModeIgnoreCase(String jobMode);

    @Query("SELECT c FROM Candidate c WHERE " +
            "(:skill IS NULL OR LOWER(c.skills) LIKE LOWER(CONCAT('%', :skill, '%'))) AND " +
            "(:location IS NULL OR LOWER(c.location) = LOWER(:location)) AND " +
            "(:jobMode IS NULL OR LOWER(c.jobMode) = LOWER(:jobMode))")
    List<Candidate> filterCandidates(
            @Param("skill") String skill,
            @Param("location") String location,
            @Param("jobMode") String jobMode
    );
}