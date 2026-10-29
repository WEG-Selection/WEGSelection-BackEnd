
package com.example.WEG_Selection.conversa.repository;

import com.example.WEG_Selection.conversa.model.Conversa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface ConversaRepository extends
        JpaRepository<Conversa, Long>,
        JpaSpecificationExecutor<Conversa> {
}
