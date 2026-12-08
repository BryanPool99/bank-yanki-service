package com.bank.yanki.application.service;

import com.bank.yanki.domain.DocumentType;
import java.util.Arrays;
import java.util.List;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
public class CatalogService {

	@Cacheable("yanki-document-types")
	public List<String> documentTypes() {
		return Arrays.stream(DocumentType.values()).map(Enum::name).toList();
	}
}
