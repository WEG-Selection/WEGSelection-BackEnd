package com.example.WEG_Selection.aprendiz.model.enums;

import lombok.Getter;

/**
 * Disciplinas/matérias do programa de aprendizagem, agrupadas por área técnica.
 * Cada valor carrega o nome de exibição e um peso padrão usado nos cálculos de média.
 *
 * <p>Atende RF07-A6 e RF07-A7 (specs/001-aprendizes-e-turmas) e serve de insumo à
 * média relevante do matching (specs/004-matching).</p>
 */
@Getter
public enum Materia {

    // ==========================================
    // 1. TI, SOFTWARE, DADOS & REDES
    // ==========================================
    INTRODUCAO_TIC("Introdução a Tecnologia da Informação e Comunicação", 1.0),
    IMPLANTACAO_BANCO_DADOS("Implantação de Banco de Dados", 2.0),
    ARQUITETURA_HARDWARE_SOFTWARE("Arquitetura de Hardware e Software", 1.5),
    LOGICA_PARADIGMAS("Lógica e Paradigmas com Multiprocessamento", 2.0),
    LOGICA_PROGRAMACAO("Lógica de Programação", 1.5),
    FUNDAMENTOS_DEV_SOFTWARE("Fundamentos do Desenvolvimento de Software", 1.2),
    METODOLOGIAS_AGEIS("Metodologias Ágeis e Versionamento", 1.5),
    PROGRAMACAO_FRONT_END("Programação Front-End", 2.0),
    PROGRAMACAO_BACK_END("Programação Back-End", 2.0),
    PROGRAMACAO_MOBILE("Programação de Aplicativos Mobile", 1.8),
    DESENVOLVIMENTO_INTERFACES_VISUALIZACAO("Desenvolvimento de Interfaces para Visualização de Dados", 1.5),
    DESENVOLVIMENTO_INTERFACES_SOFTWARE_INDUSTRIAL("Desenvolvimento de Interfaces de Softwares em Aplicações Industriais", 1.5),
    PROTOTIPACAO_INTERFACES("Prototipação de Interfaces de Sistemas", 1.2),
    ANALISE_MODELAGEM_SISTEMAS("Análise e Modelagem de Sistemas", 1.8),
    ARQUITETURA_SISTEMAS("Arquitetura de Sistemas", 2.0),
    IMPLANTACAO_SISTEMAS("Implantação de Sistemas", 1.5),
    MANUTENCAO_SISTEMAS("Manutenção de Sistemas", 1.2),
    APLICACOES_SERVICOS_NUVEM("Aplicações de Serviços em Nuvem", 1.5),
    COMPUTACAO_NUVEM("Computação em Nuvem", 1.8),
    BOAS_PRATICAS_DEV("Boas Práticas em Desenvolvimento, Modelagem e Testes de Sistemas", 2.0),
    CIENCIA_DADOS("Ciência de Dados", 2.0),
    TRATAMENTO_DADOS_BIG_DATA("Tratamento de Dados e Big Data para Integração de Sistemas Industriais", 2.0),
    GOVERNANCA_DADOS_WEG("Processos de Governança de Dados WEG", 1.5),
    TECNOLOGIAS_SEGURANCA_INFORMACAO("Tecnologias da Segurança da Informação", 1.8),
    IMPLEMENTACAO_SOFTWARE_GERENCIAMENTO("Implementação de Software de Gerenciamento", 1.5),
    FUNDAMENTOS_UI_UX("Fundamentos de UI / UX", 1.2),
    ARQUITETURA_REDES("Arquitetura de Redes", 1.2),
    SERVICOS_REDES("Serviços de Redes", 1.2),
    FUNDAMENTOS_REDES_COMUNICACAO("Fundamentos de Redes de Comunicação", 1.2),
    REDES_COMUNICACAO_SUPERVISORIOS("Redes de Comunicação e Sistemas Supervisórios", 1.5),
    REDES_COMUNICACAO_INDUSTRIAL("Redes de Comunicação Industrial", 1.5),
    COMUNICACAO_INFORMATECA_APLICADA("Comunicação e Informática Aplicada", 1.0),

    // ==========================================
    // 2. ELETRÔNICA, SISTEMAS ELETRÔNICOS & INSTRUMENTAÇÃO
    // ==========================================
    DISPOSITIVOS_ELETRONICOS_ANALOGICOS_POTENCIA("Dispositivos Eletrônicos Analógicos e de Potência", 1.5),
    MONTAGEM_INSTALACAO_SISTEMAS_ELETRONICOS("Montagem e Instalação de Sistemas Eletrônicos", 1.5),
    PROGRAMACAO_DISPOSITIVOS_ELETRONICOS("Programação de Dispositivos Eletrônicos", 1.5),
    GESTÃO_MANUTENCAO_SISTEMAS_ELETRONICOS("Gestão da Manutenção de Sistemas Eletrônicos", 1.2),
    GESTÃO_MONTAGEM_INSTALACAO_SISTEMAS_ELETRONICOS("Gestão da Montagem e Instalação de Sistemas Eletrônicos", 1.2),
    PROJETOS_SISTEMAS_ELETRONICOS("Projetos de Sistemas Eletrônicos", 1.5),
    SISTEMAS_ELETRONICOS_DIGITAIS("Sistemas Eletrônicos Digitais", 1.5),
    ELETRONICA_SISTEMAS_AUTOMACAO_TI("Eletrônica Aplicada à Sistemas de Automação e TI", 1.2),
    CIRCUITO_IMPRESSO("Desenvolvimento de Placa de Circuito Impresso", 1.2),
    SISTEMAS_EMBARCADOS_MICROCONTROLADOS("Sistemas Embarcados e Microcontrolados", 1.8),

    // ==========================================
    // 3. AUTOMAÇÃO, ROBÓTICA, IOT & IA
    // ==========================================
    CLP("Controladores Lógicos Programáveis", 1.5),
    INTERFACES_AUTOMACAO("Interfaces para Sistemas de Automação", 1.2),
    CELULAS_ROBOTIZADAS("Programação de Células Robotizadas", 1.5),
    AUTOMACAO_INDUSTRIAL("Automação Industrial", 1.2),
    PROJETO_SISTEMAS_AUTOMATIZADOS_SEGURANCA("Projeto de Sistemas Automatizados e Segurança", 1.5),
    CYBERSISTEMAS_AUTOMACAO("Conectividade e de Cybersistemas para Automação", 1.2),
    PROJETOS_INTEGRACAO_CYBERSISTEMAS("Projetos de Integração de Cybersistemas para Automação", 1.5),
    IOT_CONECTIVIDADE("IoT e Conectividade", 1.5),
    PROGRAMACAO_IOT("Programação IoT", 1.8),
    PROGRAMACAO_COLETA_DADOS("Programação para Coleta de Dados em Automação", 1.5),
    INTEGRACAO_SENSORES_DISPOSITIVOS("Integração de Sensores e Dispositivos de Automação", 1.5),
    IA_ANALISE_DADOS_INDUSTRIAIS("Inteligência Artificial e Ferramentas para Análise de Dados em Sistemas Industriais", 2.0),
    INTERCONEXAO_SISTEMAS_AUTOMACAO_TI("Interconexão em Sistemas de Automação e TI", 1.5),
    MANUTENCAO_SISTEMAS_AUTOMACAO_TI("Manutenção de Sistemas de Automação e TI", 1.2),
    GESTAO_PROJETOS_AUTOMACAO_TI("Gestão de Projetos de Automação e TI", 1.5),
    REALIDADE_VIRTUAL_SIMULACAO("Realidade Virtual aplicada à Simulação Industrial", 1.5),
    REALIDADE_AUMENTADA_VIRTUAL("Realidade Aumentada/Virtual", 1.2),
    SISTEMAS_ARMAZENAMENTO_DADOS_AUTOMACAO("Sistemas de Armazenamento de Dados para Automação", 1.5),
    MANUFATURA_ADITIVA("Manufatura Aditiva", 1.2),

    // ==========================================
    // 4. ELETRICIDADE, POTÊNCIA & MOTORES
    // ==========================================
    FUNDAMENTOS_ELETRICIDADE("Fundamentos de Eletricidade", 1.0),
    FUNDAMENTOS_SISTEMAS_ELETRICOS("Fundamentos de Sistemas Elétricos", 1.0),
    ELETROELETRONICA_CORRENTE_ALTERNADA("Fundamentos da Eletroeletrônica em Corrente Alternada", 1.2),
    ELETROELETRONICA_CORRENTE_CONTINUA("Fundamentos da Eletroeletrônica em Corrente Contínua", 1.2),
    ELETROELETRONICA_APLICADA("Fundamentos da Eletroeletrônica Aplicada", 1.0),
    ACIONAMENTOS_INDUSTRIAS("Acionamentos Industriais", 1.2),
    ACIONAMENTOS_ELETRICOS_INDUSTRIAIS("Acionamentos Elétricos Industriais", 1.2),
    INSTALACAO_MANUTENCAO_ELETRICA_PREDIAL("Instalação e Manutenção Elétrica Predial", 1.2),
    MANUTENCAO_ELETRICA_INDUSTRIAL("Manutenção Elétrica Industrial", 1.2),
    PROJETOS_ELETRICOS_INDUSTRIAIS("Projetos Elétricos Industriais", 1.5),
    PROJETOS_ELETRICOS_PREDIAIS("Projetos Elétricos Prediais", 1.2),
    PROJETOS_INSTALACOES_ELETRICAS_POTENCIA("Projetos de Instalações Elétricas de Potência", 1.5),
    INSTALACAO_SISTEMAS_ELETRICOS_POTENCIA("Instalação de Sistemas Elétricos de Potência", 1.5),
    OPERACAO_SISTEMAS_ELETRICOS_POTENCIA("Operação de Sistemas Elétricos de Potência", 1.5),
    INTEGRACAO_SISTEMAS_ELETRICOS_AUTOMATIZADOS("Integração de Sistemas Elétricos Automatizados", 1.5),
    INTEGRACAO_SISTEMAS_ENERGIAS_RENOVAVEIS("Integração de Sistemas Energias Renováveis", 1.5),
    MONTAGEM_MAQUINAS_ELETRICAS("Montagem de Máquinas Elétricas", 1.2),
    MONTAGEM_TRANSFORMADORES_MOTORES("Montagem de Transformadores e Motores de Indústria", 1.2),
    BOBINAGEM_AUTOMATIZADA("Processos de Bobinagem Automatizados", 1.2),
    ESTATORES_BOBINADOS_BAIXA("Processos de Fabricação de Estatores Bobinados de Baixa", 1.2),
    ESTATORES_BOBINADOS_MEDIA("Fabricação de Estatores Bobinados de Média", 1.2),
    TECNOLOGIA_BOBINAGEM("Tecnologia dos Processos de Bobinagem", 1.0),
    EFICIENCIA_ENERGETICA("Eficiência Energética", 1.0),

    // ==========================================
    // 5. QUÍMICA INDUSTRIAL, TINTAS & PROCESSOS LABORATORIAIS
    // ==========================================
    ANALISES_INSTRUMENTAIS("Análises Instrumentais", 1.0),
    ANALISES_MICROBIOLOGICAS("Análises Microbiológicas", 1.0),
    CONTROLE_PROCESSOS_LABORATORIAIS("Controle dos Processos Industriais e Laboratoriais", 1.0),
    METODOS_ANALITICOS("Desenvolvimento de Métodos Analíticos, Produtos e Processos", 1.0),
    FUNDAMENTOS_TECNICAS_LABORATORIAIS("Fundamentos das Técnicas Laboratoriais", 1.0),
    FUNDAMENTOS_BIOQUIMICA_MICROBIOLOGIA("Fundamentos de Bioquímica e Microbiologia", 1.0),
    FUNDAMENTOS_PROCESSOS_QUIMICOS_INDUSTRIAIS("Fundamentos de Processos Químicos Industriais", 1.2),
    FUNDAMENTOS_QUIMICA_GERAL_INORGANICA("Fundamentos de Química Geral e Inorgânica", 1.0),
    FUNDAMENTOS_QUIMICA_ORGANICA("Fundamentos de Química Orgânica", 1.0),
    FISICO_QUIMICA_APLICADA("Físico-química Aplicada", 1.2),
    OPERACAO_PROCESSOS_INDUSTRIAIS("Operação de Processos Industriais", 1.2),
    OPERACOES_UNITARIAS_LABORATORIAIS("Operações Unitárias Laboratoriais", 1.2),
    FABRICACAO_RESINAS_VERNIZES("Processos de Fabricação de Resinas e Vernizes", 1.2),
    FABRICACAO_TINTAS_LIQUIDAS("Processos de Fabricação de Tintas Líquidas", 1.2),
    FABRICACAO_TINTAS_PO("Processos de Fabricação de Tintas em Pó", 1.2),
    QUIMICA_ANALITICA("Química Analítica", 1.2),
    QUIMICA_ORGANICA_EXPERIMENTAL("Química Orgânica Experimental", 1.2),
    TRATAMENTO_AGUAS_EFLUENTES("Tratamento de Águas e Efluentes e Controle de Emissões", 1.2),

    // ==========================================
    // 6. MECÂNICA, DESENHO TÉCNICO & MANUFATURA
    // ==========================================
    FUNDAMENTOS_MECANICA("Fundamentos de Mecânica", 1.0),
    FUNDAMENTOS_MATEMATICA_FISICA("Fundamentos de Matemática e Física", 1.0),
    DESENHO_TECNICO_MECANICO("Desenho Técnico Mecânico", 1.0),
    DESENHO_TECNICO_ELETRO("Desenho Técnico Elétrico", 1.0),
    DESENHO_TECNICO_PROJETOS_ELETRICOS("Desenho Técnico Aplicado a Projetos Elétricos", 1.0),
    FUNDAMENTOS_METROLOGIA_DESENHO_TECNICO("Fundamentos da Metrologia e Desenho Técnico", 1.0),
    INDUSTRIA_4_0("Introdução à Indústria 4.0", 1.2),
    SISTEMAS_MANUFATURA_WMS("Fundamentos de Sistemas de Manufatura - WMS", 1.0),
    INTRODUCAO_QUALIDADE_PRODUTIVIDADE("Introdução a Qualidade e Produtividade", 1.0),
    SUSTENTABILIDADE_PROCESSOS("Sustentabilidade nos Processos Industriais", 1.0),
    GESTAO_OPERACIONAL_INTEGRADA("Gestão Operacional Integrada", 1.2),

    // ==========================================
    // 7. PROJETOS, GESTÃO & TRANSVERSAIS
    // ==========================================
    INTRODUCAO_DESENVOLVIMENTO_PROJETOS("Introdução ao Desenvolvimento de Projetos", 1.2),
    MODELAGEM_PROJETOS_INOVACAO("Modelagem de Projetos de Inovação", 1.2),
    PROTOTIPAGEM_NEGOCIOS_INOVADORES("Prototipagem de Negócios Inovadores", 1.2),
    IMPLEMENTACAO_NEGOCIOS_INOVADORES("Implementação de Negócios Inovadores", 1.2),
    CRIATIVIDADE_IDEACAO_PROJETOS_INOVACAO("Criatividade e Ideação em Projetos de Inovação", 1.0),
    PESQUISAS_APLICACAO_PRODUTOS_SERVICOS("Pesquisas e Aplicação de Produtos e Serviços", 1.0),
    GESTÃO_EQUIPES_TRABALHO("Gestão de Equipes de Trabalho", 1.2),
    APRIMORAMENTO_PROFISSIONAL("Aprimoramento Profissional", 1.0),
    DESENVOLVIMENTO_SOCIOPROFISSIONAL("Desenvolvimento Socioprofissional", 1.0),
    INGLES_TECNICO("Inglês Técnico", 1.0),
    FUNDAMENTOS_MATEMATICA("Fundamentos da Matemática", 1.0),
    PROCESSOS_PRODUTOS_WEG("Processos e Produtos WEG", 1.0),
    SAUDE_SEGURANCA_TRABALHO("Saúde e Segurança no Trabalho", 1.0),
    FUNDAMENTOS_ESG("Fundamentos de ESG - Ambiental, Social e Governança", 1.0);

    private final String nomeExibicao;
    private final double pesoPadrao;

    Materia(String nomeExibicao, double pesoPadrao) {
        this.nomeExibicao = nomeExibicao;
        this.pesoPadrao = pesoPadrao;
    }

    /**
     * Identifica a matéria correspondente ao cabeçalho de uma planilha de importação.
     * A comparação ignora quebras de linha e espaços extras, é case-insensitive e
     * aceita correspondência parcial nos dois sentidos.
     *
     * @param headerText texto do cabeçalho da coluna da planilha
     * @return matéria correspondente ou {@code null} quando o cabeçalho é vazio ou não casa
     */
    public static Materia deCabecalho(String headerText) {
        if (headerText == null || headerText.isBlank() || headerText.trim().equals("#")) {
            return null;
        }

        String limpo = headerText.replaceAll("\\r?\\n", " ")
                .replaceAll("\\s+", " ")
                .trim()
                .toLowerCase();

        for (Materia m : values()) {
            String nomeMateria = m.getNomeExibicao().toLowerCase();
            if (limpo.contains(nomeMateria) || nomeMateria.contains(limpo)) {
                return m;
            }
        }
        return null;
    }
}