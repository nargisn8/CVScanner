package com.cvscanner.backend.batch.pipeline;

import org.springframework.batch.item.ItemReader;
import java.io.File;
import java.util.Iterator;
import java.util.List;

public class CvFileItemReader implements ItemReader<File> {

    private final Iterator<File> fileIterator;

    public CvFileItemReader(List<File> files) {
        this.fileIterator = files.iterator();
    }

    @Override
    public File read() {
        if (fileIterator != null && fileIterator.hasNext()) {
            return fileIterator.next();
        }
        return null;
    }
}