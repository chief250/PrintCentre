<?php
declare(strict_types=1);

require_once __DIR__ . '/db.php';

require_method('POST', 'DELETE');
$pdo = get_pdo();
$user = require_auth($pdo, 'staff_requester');

$input = get_request_input();
$requestId = filter_var($input['request_id'] ?? ($_GET['request_id'] ?? null), FILTER_VALIDATE_INT);
if ($requestId === false || $requestId < 1) {
    send_json(400, [
        'success' => false,
        'message' => 'Valid request_id is required.',
    ]);
}

$existing = fetch_job_with_requester($pdo, (int) $requestId);
if (!$existing) {
    send_json(404, [
        'success' => false,
        'message' => 'Print request not found.',
    ]);
}

if ((int) $existing['requester_id'] !== (int) $user['user_id']) {
    send_json(403, [
        'success' => false,
        'message' => 'Access denied. You can only cancel your own print requests.',
    ]);
}

if ($existing['deleted_at'] !== null) {
    send_json(400, [
        'success' => false,
        'message' => 'This print request has already been cancelled.',
    ]);
}

if ($existing['status'] !== 'pending') {
    send_json(400, [
        'success' => false,
        'message' => 'Only pending jobs can be cancelled.',
    ]);
}

// Soft-delete only: set deleted_at, retain row, uploaded PDF file, and requester relationship
$stmt = $pdo->prepare(
    'UPDATE PrintRequests
     SET deleted_at = NOW()
     WHERE request_id = :request_id AND requester_id = :requester_id AND deleted_at IS NULL AND status = :pending_status'
);
$stmt->execute([
    ':request_id'     => (int) $requestId,
    ':requester_id'   => (int) $user['user_id'],
    ':pending_status' => 'pending',
]);

$cancelled = fetch_job_with_requester($pdo, (int) $requestId);

send_json(200, [
    'success' => true,
    'message' => 'Print request cancelled.',
    'job'     => $cancelled ? format_job_row($cancelled) : null,
]);
