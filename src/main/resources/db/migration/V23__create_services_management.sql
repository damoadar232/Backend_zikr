CREATE TABLE services (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    name                VARCHAR(200) NOT NULL,
    slug                VARCHAR(240) NOT NULL,
    description         TEXT         NOT NULL,
    cover_image_url     VARCHAR(2048) NULL,
    cover_image_public_id VARCHAR(255) NULL,
    display_order       INT          NOT NULL DEFAULT 0,
    status              VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    created_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_services PRIMARY KEY (id),
    CONSTRAINT uq_services_slug UNIQUE (slug),
    CONSTRAINT ck_services_status CHECK (status IN ('DRAFT', 'PUBLISHED'))
);

CREATE INDEX idx_services_status ON services (status);
CREATE INDEX idx_services_display_order ON services (display_order);
CREATE INDEX idx_services_status_display_order ON services (status, display_order);
CREATE INDEX idx_services_name ON services (name);

CREATE TABLE service_portfolio (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    service_id     BIGINT        NOT NULL,
    title          VARCHAR(200)  NOT NULL,
    description    TEXT          NULL,
    media_type     VARCHAR(20)   NOT NULL,
    media_url      VARCHAR(2048) NULL,
    thumbnail_url  VARCHAR(2048) NULL,
    external_url   VARCHAR(2048) NULL,
    display_order  INT           NOT NULL DEFAULT 0,
    status         VARCHAR(20)   NOT NULL DEFAULT 'DRAFT',
    created_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_service_portfolio PRIMARY KEY (id),
    CONSTRAINT fk_service_portfolio_service FOREIGN KEY (service_id)
        REFERENCES services (id) ON DELETE CASCADE,
    CONSTRAINT ck_service_portfolio_media_type CHECK (
        media_type IN ('VIDEO', 'IMAGE', 'AUDIO', 'EXTERNAL_LINK', 'OTHER')),
    CONSTRAINT ck_service_portfolio_status CHECK (status IN ('DRAFT', 'PUBLISHED'))
);

CREATE INDEX idx_service_portfolio_service ON service_portfolio (service_id);
CREATE INDEX idx_service_portfolio_status ON service_portfolio (status);
CREATE INDEX idx_service_portfolio_media_type ON service_portfolio (media_type);
CREATE INDEX idx_service_portfolio_service_status ON service_portfolio (service_id, status);
CREATE INDEX idx_service_portfolio_service_display ON service_portfolio (service_id, display_order);
