package org.vulnfollowup.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.vulnfollowup.repository.AppUserRepository;
import org.vulnfollowup.repository.AssetRepository;
import org.vulnfollowup.repository.RoleRepository;
import org.vulnfollowup.repository.VulnerabilityRepository;

// Al arrancar muestra cuantos registros hay, para comprobar que la conexion funciona
@Component
public class DatabaseCheck implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseCheck.class);

    private final RoleRepository roleRepository;
    private final AppUserRepository userRepository;
    private final AssetRepository assetRepository;
    private final VulnerabilityRepository vulnerabilityRepository;

    public DatabaseCheck(RoleRepository roleRepository, AppUserRepository userRepository,
                         AssetRepository assetRepository, VulnerabilityRepository vulnerabilityRepository) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.assetRepository = assetRepository;
        this.vulnerabilityRepository = vulnerabilityRepository;
    }

    @Override
    public void run(String... args) {
        log.info("Conexion a la BD correcta -> roles: {}, usuarios: {}, activos: {}, vulnerabilidades: {}",
                roleRepository.count(), userRepository.count(),
                assetRepository.count(), vulnerabilityRepository.count());
    }
}
