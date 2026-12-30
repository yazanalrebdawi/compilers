<?php
require_once __DIR__ . '/helpers.php';
webflow_boot();
webflow_seed([]);
if (array_key_exists('name', $_POST)) {
    webflow_set('name', $_POST['name']);
}
if (array_key_exists('pass', $_POST)) {
    webflow_set('pass', $_POST['pass']);
}
if ((webflow_equals(webflow_val('name'), 'admin') && webflow_equals(webflow_val('pass'), 'admin123'))) {
    webflow_set('role', 'admin');
    webflow_go('adminHome.php');
} else {
    if ((webflow_equals(webflow_val('name'), 'user') && webflow_equals(webflow_val('pass'), 'user123'))) {
        webflow_set('role', 'user');
        webflow_go('userHome.php');
    } else {
        webflow_flash('Invalid login');
        webflow_go('login.php');
    }
}
webflow_go('login.php');
