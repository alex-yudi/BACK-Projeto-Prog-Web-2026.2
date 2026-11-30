-- ATENÇÃO: o TRUNCATE abaixo apaga TODOS os dados do banco (todas as tabelas),
-- de propósito, para o seed sempre partir de um estado limpo e previsível. Só
-- rode isso enquanto o banco só tiver dado de teste/demonstração.
--
-- Popula uma linha de cada entidade, com nomes genéricos e texto simulado.
-- Não usa a API: insere direto no banco, então bypassa as regras de negócio
-- (por isso o negócio fica sem dono e já nasce com um pedido de reivindicação
-- pendente — é assim que essas duas coisas convivem sem violar regra nenhuma).
--
-- Endereços: CEPs reais de Mossoró/RN (conferidos no ViaCEP) e coordenadas da
-- rua tiradas do Photon/OpenStreetMap. O CEP 59600000 usado antes não existe
-- nas bases de CEP e não serve mais, porque a API agora resolve o endereço pelo CEP.
--
-- No fim, um SELECT mostra os ids gerados: copie-os para as variáveis do
-- topo do apresentacao.http (negocioSeedId, ofertaSeedId, reivindicacaoSeedId).
TRUNCATE TABLE avaliacoes,
avisos,
ofertas,
reivindicacoes,
seguidores,
visualizacoes,
negocio_catalogo,
negocios,
usuarios
RESTART IDENTITY CASCADE;

WITH
    novo_admin AS (
        INSERT INTO
            usuarios (
                nome,
                email,
                senha,
                cep,
                numero,
                bairro,
                cidade,
                uf,
                role
            )
        VALUES (
                'Admin',
                'admin@bairro.com',
                '$2a$10$ICoUEMZqlgNcl65xbtdL8u8RPXeI2O8J.AuVE7MDVsfEEXDs7lOS2', -- senha: Admin123!
                '59600200',
                '1',
                'Centro',
                'Mossoró',
                'RN',
                'ADMIN'
            ) RETURNING id
    ),
    novo_usuario AS (
        INSERT INTO
            usuarios (
                nome,
                email,
                senha,
                cep,
                numero,
                bairro,
                cidade,
                uf,
                role
            )
        VALUES (
                'Usuário Exemplo',
                'usuario.exemplo@bairro.com',
                '$2a$10$SXP2Dl1c4x4OADblRbikueql8.M7T8zG0LW.w6n7nDkyMuOkcoo0S', -- senha: Usuario123!
                '59607330',
                '100',
                'Nova Betânia',
                'Mossoró',
                'RN',
                'USER'
            ) RETURNING id
    ),
    novo_negocio AS (
        INSERT INTO
            negocios (
                nome,
                categoria,
                cep,
                numero,
                logradouro,
                bairro,
                cidade,
                uf,
                latitude,
                longitude,
                descricao,
                dono_id,
                version
            )
        VALUES (
                'Negócio Exemplo',
                'MERCADO',
                '59600200',
                '120',
                'Rua Coronel Gurgel',
                'Centro',
                'Mossoró',
                'RN',
                -5.192900,
                -37.343100,
                'Negócio de exemplo, criado para demonstração.',
                NULL,
                0
            ) RETURNING id
    ),
    nova_oferta AS (
        INSERT INTO
            ofertas (
                negocio_id,
                nome,
                descricao,
                preco,
                unidade,
                criado_em
            )
        SELECT id, 'Oferta Exemplo', 'Oferta de exemplo, criada para demonstração.', 19.90, 'kg', now()
        FROM novo_negocio RETURNING id
    ),
    novo_aviso AS (
        INSERT INTO
            avisos (
                negocio_id,
                autor_id,
                categoria,
                texto,
                criado_em
            )
        SELECT n.id, u.id, 'ATENDIMENTO', 'Aviso de exemplo, criado para demonstração.', now()
        FROM
            novo_negocio n,
            novo_usuario u RETURNING id
    ),
    nova_avaliacao AS (
        INSERT INTO
            avaliacoes (
                aviso_id,
                usuario_id,
                util,
                criado_em
            )
        SELECT a.id, u.id, true, now()
        FROM
            novo_aviso a,
            novo_usuario u RETURNING id
    ),
    nova_reivindicacao AS (
        INSERT INTO
            reivindicacoes (
                negocio_id,
                usuario_id,
                justificativa,
                status,
                criado_em
            )
        SELECT n.id, u.id, 'Justificativa de exemplo, criada para demonstração.', 'PENDENTE', now()
        FROM
            novo_negocio n,
            novo_usuario u RETURNING id
    )
SELECT (
        SELECT id
        FROM novo_admin
    ) AS admin_id,
    (
        SELECT id
        FROM novo_usuario
    ) AS usuario_id,
    (
        SELECT id
        FROM novo_negocio
    ) AS negocio_id,
    (
        SELECT id
        FROM nova_oferta
    ) AS oferta_id,
    (
        SELECT id
        FROM novo_aviso
    ) AS aviso_id,
    (
        SELECT id
        FROM nova_avaliacao
    ) AS avaliacao_id,
    (
        SELECT id
        FROM nova_reivindicacao
    ) AS reivindicacao_id;

-- Mais negócios (sem dono), para o mapa, a busca por raio e o seletor de bairro terem o que
-- mostrar: 3 no Centro, 1 em Nova Betânia (cerca de 3,7 km do Centro) e 1 em Santo Antônio.
INSERT INTO
    negocios (
        nome,
        categoria,
        cep,
        numero,
        logradouro,
        bairro,
        cidade,
        uf,
        latitude,
        longitude,
        descricao,
        dono_id,
        version
    )
VALUES (
        'Mercado Bom Preço',
        'MERCADO',
        '59600150',
        '450',
        'Avenida Augusto Severo',
        'Centro',
        'Mossoró',
        'RN',
        -5.190530,
        -37.344783,
        'Mercado de bairro com feira toda semana.',
        NULL,
        0
    ),
    (
        'Padaria Pão Dourado',
        'PADARIA',
        '59600155',
        '87',
        'Rua Juvenal Lamartine',
        'Centro',
        'Mossoró',
        'RN',
        -5.188672,
        -37.345263,
        'Pão francês quentinho às 6h e às 16h.',
        NULL,
        0
    ),
    (
        'Costura da Dona Ana',
        'SERVICOS',
        '59607330',
        '210',
        'Avenida João da Escóssia',
        'Nova Betânia',
        'Mossoró',
        'RN',
        -5.172655,
        -37.376968,
        'Ajustes, barras e consertos de roupa.',
        NULL,
        0
    ),
    (
        'Mercearia Central',
        'MERCADO',
        '59619400',
        '501',
        'Avenida Rio Branco',
        'Santo Antônio',
        'Mossoró',
        'RN',
        -5.172539,
        -37.342555,
        'Mercearia com produtos de limpeza e hortifruti.',
        NULL,
        0
    );

-- Catálogo (seção "Catálogo" do perfil), na ordem em que aparece.
INSERT INTO negocio_catalogo (negocio_id, posicao, item)
SELECT n.id, c.posicao, c.item
FROM negocios n
    JOIN (
        VALUES ('Negócio Exemplo', 0, 'Arroz 5kg'),
            ('Negócio Exemplo', 1, 'Feijão'),
            ('Negócio Exemplo', 2, 'Café'),
            ('Mercado Bom Preço', 0, 'Carne moída'),
            ('Mercado Bom Preço', 1, 'Frango'),
            ('Padaria Pão Dourado', 0, 'Pão francês'),
            ('Padaria Pão Dourado', 1, 'Bolo de milho')
    ) AS c (negocio, posicao, item) ON c.negocio = n.nome;

-- Seguidores: o admin segue o negócio do seed; o usuário do seed segue outros dois.
INSERT INTO seguidores (negocio_id, usuario_id, criado_em)
SELECT n.id, u.id, now()
FROM negocios n
    JOIN usuarios u ON (n.nome, u.email) IN (
        ('Negócio Exemplo', 'admin@bairro.com'),
        ('Mercado Bom Preço', 'usuario.exemplo@bairro.com'),
        ('Padaria Pão Dourado', 'usuario.exemplo@bairro.com')
    );

-- Visualizações do perfil do negócio do seed: 12 nos últimos 6 dias (entram na métrica da
-- semana) e 3 há 10 dias (ficam de fora).
INSERT INTO visualizacoes (negocio_id, criado_em)
SELECT n.id, now() - (g * interval '12 hours')
FROM negocios n, generate_series(0, 11) AS g
WHERE n.nome = 'Negócio Exemplo'
UNION ALL
SELECT n.id, now() - interval '10 days'
FROM negocios n, generate_series(1, 3)
WHERE n.nome = 'Negócio Exemplo';

-- Um segundo aviso no negócio do seed, já confirmado pelo dono (não conta em "avisos p/ revisar").
INSERT INTO avisos (negocio_id, autor_id, categoria, texto, criado_em, resposta_dono, respondido_em)
SELECT n.id, u.id, 'PRECO', 'Aviso de exemplo já confirmado pelo dono.', now(), 'CONFIRMADO', now()
FROM negocios n, usuarios u
WHERE n.nome = 'Negócio Exemplo' AND u.email = 'admin@bairro.com';
