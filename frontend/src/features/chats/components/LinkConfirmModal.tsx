import styles from '../styles/LinkConfirmModal.module.scss';

interface LinkConfirmModalProps {
	href: string;
	isThreat?: boolean;
	isUnavailable?: boolean;
	threatTypes?: string[];
	onCancel: () => void;
	onConfirm: () => void;
}

function LinkConfirmModal({
	  href,
	  isThreat = false,
	  isUnavailable = false,
	  threatTypes = [],
	  onCancel,
	  onConfirm,
}: LinkConfirmModalProps) {
	const title = isThreat
		? 'Dangerous link'
		: isUnavailable
		? 'Verification is unavailable'
		: 'Open link';

	return (
		<div className={styles.overlay} onClick={onCancel}>
			<div
				className={`${styles.modal} ${isThreat ? styles.modalDanger : ''}`}
				onClick={(e) => e.stopPropagation()}
			>
				<h3 className={styles.title}>{title}</h3>

				{isThreat ? (
					<p className={styles.description}>
						This link is marked as potentially dangerous
						{threatTypes.length > 0 && <> ({threatTypes.join(', ')})</>}.
						Open it only if you trust the source.
					</p>
				) : (<>
						<p className={styles.description}>
							Link verification is temporarily unavailable — this link hasn’t been checked for safety.
						</p>
						<p className={styles.description}>
							Do you want to open <span className={styles.link}>{href}</span>?
						</p>
					</>
				)}

				{isThreat && <p className={styles.link}>{href}</p>}

				<div className={styles.actions}>
					<button className={styles.cancelBtn} onClick={onCancel}>
						CANCEL
					</button>
					<button className={styles.openBtn} onClick={onConfirm}>
						{isThreat ? 'OPEN ANYWAY' : 'OPEN'}
					</button>
				</div>
			</div>
		</div>
	);
}

export default LinkConfirmModal;