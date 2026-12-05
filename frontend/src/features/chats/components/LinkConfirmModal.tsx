import styles from '../styles/LinkConfirmModal.module.scss';

interface LinkConfirmModalProps {
	href: string;
	onCancel: () => void;
	onConfirm: () => void;
}

function LinkConfirmModal({ href, onCancel, onConfirm }: LinkConfirmModalProps) {
	return (
		<div className={styles.overlay} onClick={onCancel}>
			<div className={styles.modal} onClick={(e) => e.stopPropagation()}>
				<h3 className={styles.title}>Open Link</h3>

				<p className={styles.description}>
					Do you want to open <span className={styles.link}>{href}</span>?
				</p>

				<div className={styles.actions}>
					<button className={styles.cancelBtn} onClick={onCancel}>
						CANCEL
					</button>
					<button className={styles.openBtn} onClick={onConfirm}>
						OPEN
					</button>
				</div>
			</div>
		</div>
	);
}

export default LinkConfirmModal;