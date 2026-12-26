package com.defulo.api.features.rtv.repository;

import com.defulo.api.features.rtv.model.Rtv;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RtvRepository extends JpaRepository<Rtv, Long> {
}
