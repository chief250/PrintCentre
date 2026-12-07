<?php
declare(strict_types=1);

/**
 * Campus Print Centre API Configuration
 *
 * For AwardSpace deployment:
 *   Update DB_HOST, DB_NAME, DB_USER, DB_PASS below with your AwardSpace MySQL database credentials.
 * For local XAMPP testing:
 *   Create a file named `config.local.php` in this same folder returning an array of overrides,
 *   or update the constants directly before uploading.
 */

$localConfigPath = __DIR__ . '/config.local.php';
$localOverrides = file_exists($localConfigPath) ? (array) require $localConfigPath : [];

define('DB_HOST', (string) ($localOverrides['DB_HOST'] ?? 'fdb1030.awardspace.net'));
define('DB_NAME', (string) ($localOverrides['DB_NAME'] ?? 'your_awardspace_db_name'));
define('DB_USER', (string) ($localOverrides['DB_USER'] ?? 'your_awardspace_db_user'));
define('DB_PASS', (string) ($localOverrides['DB_PASS'] ?? 'your_awardspace_db_password'));
define('DB_CHARSET', 'utf8mb4');

$appSecret = (string) ($localOverrides['APP_SECRET'] ?? getenv('PRINT_CENTRE_APP_SECRET') ?: '');
if ($appSecret === '') {
    throw new RuntimeException('Set APP_SECRET in config.local.php or PRINT_CENTRE_APP_SECRET before using the API.');
}
define('APP_SECRET', $appSecret);
define('TOKEN_TTL_SECONDS', 86400 * 7); // 7 days

define('UPLOAD_DIR', __DIR__ . '/uploads');
define('MAX_PDF_SIZE', 15 * 1024 * 1024); // 15 MB
