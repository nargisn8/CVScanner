package com.cvscanner.backend.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "candidates")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Candidate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name")
    private String fullName;

    @Column(name = "years_of_experience")
    private String yearsOfExperience;

    @Column(columnDefinition = "TEXT")
    private String skills;

    private String location;

    @Column(name = "preferred_job_type")
    private String preferredJobType;

    @Column(name = "file_name")
    private String fileName;
}