<?php
function webflow_boot(): void {
    if (session_status() !== PHP_SESSION_ACTIVE) {
        session_start();
    }
    if (!array_key_exists('flash', $_SESSION)) {
        $_SESSION['flash'] = '';
    }
    if (!array_key_exists('role', $_SESSION)) {
        $_SESSION['role'] = null;
    }
    if (!headers_sent()) {
        header('Content-Type: text/html; charset=UTF-8');
    }
}

function webflow_val(string $name): mixed {
    return $_SESSION[$name] ?? '';
}

function webflow_set(string $name, mixed $value): void {
    $_SESSION[$name] = $value;
}

function webflow_flash(string $message): void {
    $_SESSION['flash'] = $message;
}

function webflow_take_flash(): string {
    $message = (string) ($_SESSION['flash'] ?? '');
    unset($_SESSION['flash']);
    return $message;
}

function webflow_go(string $page): void {
    header('Location: ' . $page);
    exit;
}

function webflow_seed(array $defaults): void {
    foreach ($defaults as $name => $value) {
        if (!array_key_exists($name, $_SESSION)) {
            $_SESSION[$name] = $value;
        }
    }
}

function webflow_require_role(string $role, string $startPage): void {
    webflow_require_roles([$role], $startPage);
}

function webflow_require_roles(array $allowed, string $startPage): void {
    $role = $_SESSION['role'] ?? null;
    if ($role === null || $role === '' || !in_array($role, $allowed, true)) {
        webflow_flash('Access denied');
        webflow_go($startPage);
    }
}

function webflow_valid(mixed $a, mixed $b): bool {
    return trim((string) $a) !== '' && trim((string) $b) !== '';
}

function webflow_empty(mixed $value): bool {
    return trim((string) $value) === '';
}

function webflow_equals(mixed $a, mixed $b): bool {
    return (string) $a === (string) $b;
}
